import ExpoModulesCore
import Foundation
import QCloudSOE

/// `start` 的入参。字段缺失时使用适合英文句子朗读的默认值。
internal struct SpeechStartConfig: Record {
  @Field var appId: String = ""
  @Field var secretId: String = ""
  @Field var secretKey: String = ""
  @Field var token: String = ""
  @Field var refText: String = ""
  @Field var engineType: String = "16k_en"
  @Field var evalMode: Int = 1
  @Field var scoreCoeff: Double = 1.0
  @Field var vadInterval: Int = 0
  @Field var vadVolume: Int = 20
  @Field var connectTimeout: Int = 3000
}

/// 原生模块向 JS 派发事件用的回调集合。
internal struct SpeechEventEmitter {
  let onResult: (String) -> Void
  let onError: (Int, String) -> Void
  let onFinish: () -> Void
  let onLog: (String, Int) -> Void
}

internal final class SpeechModuleException: GenericException<String> {
  override var reason: String {
    param
  }
}

/// 每次会话独立的监听器：携带 token，上一会话迟到的回调不会污染新会话。
private final class SpeechOralListener: NSObject, TAIOralListener {
  private weak var manager: SpeechSessionManager?
  private let token: Int

  init(manager: SpeechSessionManager, token: Int) {
    self.manager = manager
    self.token = token
  }

  @objc func onFinish() {
    manager?.handleFinish(token: token)
  }

  @objc func onError(_ error: Error) {
    manager?.handleError(token: token, error: error)
  }

  @objc func onResult(_ result: String) {
    manager?.handleResult(token: token, result: result)
  }

  @objc func onLog(_ value: String, level: Int32) {
    manager?.handleLog(token: token, value: value, level: Int(level))
  }
}

/// 评测会话编排：持有 TAIOralController 与 PCM 数据源，负责 SDK 回调与停止等待。
///
/// 所有状态由递归锁保护；SDK 回调可能来自任意线程，也可能在 `build` 内同步触发。
final class SpeechSessionManager: NSObject {
  private let lock = NSRecursiveLock()
  private var controller: (any TAIOralController)?
  private var source: SpeechPcmDataSource?
  private var listener: SpeechOralListener?
  private var emitter: SpeechEventEmitter?
  private var stopPromise: Promise?
  private var active = false
  /// 会话代号：旧会话的迟到回调据此丢弃。
  private var token = 0

  deinit {
    cancel()
  }

  // MARK: - JS 入口

  func start(config: SpeechStartConfig, emitter: SpeechEventEmitter) throws {
    lock.lock()
    defer { lock.unlock() }

    teardownLocked()
    try validate(config)

    token += 1
    let currentToken = token

    let buffer = SpeechPcmBuffer()
    let dataSource = SpeechPcmDataSource(buffer: buffer)
    let oralConfig = TAIOralConfig()
    oralConfig.appID = config.appId
    oralConfig.secretID = config.secretId
    oralConfig.secretKey = config.secretKey
    oralConfig.token = config.token
    oralConfig.vadInterval = Int32(max(0, config.vadInterval))
    oralConfig.vadVolume = Int32(min(120, max(0, config.vadVolume)))
    oralConfig.connectTimeout = Int32(max(0, config.connectTimeout))
    #if DEBUG
    oralConfig.logLevel = .info
    #else
    oralConfig.logLevel = .error
    #endif

    _ = oralConfig.setApiParam(kTAIServerEngineType, value: config.engineType)
    _ = oralConfig.setApiParam(kTAIRefText, value: config.refText)
    _ = oralConfig.setApiParam(kTAIEvalMode, value: String(min(2, max(0, config.evalMode))))
    _ = oralConfig.setApiParam(kTAIScoreCoeff, value: String(format: "%.2f", max(0.1, config.scoreCoeff)))
    // 打开句子信息，实时接口才会返回逐词结果。
    _ = oralConfig.setApiParam(kTAISentenceInfoEnabled, value: "1")

    let oralListener = SpeechOralListener(manager: self, token: currentToken)
    self.listener = oralListener
    self.source = dataSource
    self.emitter = emitter
    self.active = true

    let built: (any TAIOralController)? = oralConfig.build(dataSource, listener: oralListener)
    // build 期间可能同步回调 onError（例如鉴权失败）并清空 emitter。
    guard let built, self.emitter != nil, self.token == currentToken else {
      teardownLocked()
      throw SpeechModuleException("评测会话初始化失败，请稍后重试")
    }
    self.controller = built
  }

  func feed(base64Pcm: String) {
    guard !base64Pcm.isEmpty,
          let data = Data(base64Encoded: base64Pcm, options: [.ignoreUnknownCharacters]) else {
      return
    }
    lock.lock()
    let currentSource = source
    lock.unlock()
    currentSource?.buffer.append(data)
  }

  /// 调用 SDK 停止并等待 onFinish/onError；由 JS 侧设置超时兜底。
  func stop(promise: Promise) {
    lock.lock()
    guard active, let controller else {
      lock.unlock()
      promise.resolve(nil)
      return
    }
    if stopPromise != nil {
      lock.unlock()
      promise.resolve(nil)
      return
    }
    stopPromise = promise
    lock.unlock()

    controller.stop()
  }

  func cancel() {
    lock.lock()
    teardownLocked()
    lock.unlock()
  }

  // MARK: - 会话回调（供 SpeechOralListener 调用）

  func handleFinish(token tokenValue: Int) {
    lock.lock()
    guard tokenValue == token, active, let emitter else {
      lock.unlock()
      return
    }
    active = false
    lock.unlock()

    emitter.onFinish()
    // 给 onResult 一点时间在 onFinish 之后到达（SDK 两个回调的顺序不保证）。
    DispatchQueue.global(qos: .userInitiated).asyncAfter(deadline: .now() + 0.1) { [weak self] in
      self?.completeFinish(token: tokenValue)
    }
  }

  func handleError(token tokenValue: Int, error: Error) {
    let nsError = error as NSError
    let code = nsError.code
    let message = nsError.localizedDescription

    lock.lock()
    guard tokenValue == token, let emitter else {
      lock.unlock()
      return
    }
    token += 1
    let pendingStop = stopPromise
    controller = nil
    source?.buffer.clear()
    source = nil
    listener = nil
    self.emitter = nil
    active = false
    stopPromise = nil
    lock.unlock()

    emitter.onError(code, message)
    pendingStop?.resolve(nil)
  }

  func handleResult(token tokenValue: Int, result: String) {
    lock.lock()
    guard tokenValue == token, let emitter else {
      lock.unlock()
      return
    }
    lock.unlock()

    emitter.onResult(result)
  }

  func handleLog(token tokenValue: Int, value: String, level: Int) {
    lock.lock()
    guard tokenValue == token, let emitter else {
      lock.unlock()
      return
    }
    lock.unlock()

    emitter.onLog(value, level)
  }

  // MARK: - 内部

  /// onFinish 后延迟清场：先等 onResult 落袋，再结束 stop 的 Promise。
  private func completeFinish(token tokenValue: Int) {
    lock.lock()
    guard tokenValue == token else {
      lock.unlock()
      return
    }
    token += 1
    let pendingStop = stopPromise
    controller = nil
    source?.buffer.clear()
    source = nil
    listener = nil
    emitter = nil
    active = false
    stopPromise = nil
    lock.unlock()

    pendingStop?.resolve(nil)
  }

  private func teardownLocked() {
    token += 1
    let controller = self.controller
    let pendingStop = stopPromise
    self.controller = nil
    source?.buffer.clear()
    source = nil
    listener = nil
    emitter = nil
    active = false
    stopPromise = nil
    pendingStop?.resolve(nil)
    controller?.cancel()
  }

  private func validate(_ config: SpeechStartConfig) throws {
    guard !config.appId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
          !config.secretId.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
          !config.secretKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
      throw SpeechModuleException("评测凭证不完整")
    }
    guard !config.refText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
      throw SpeechModuleException("参考文本不能为空")
    }
    guard !config.engineType.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
      throw SpeechModuleException("评测引擎不能为空")
    }
  }
}
