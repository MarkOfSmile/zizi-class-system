import ExpoModulesCore

/// 腾讯云口语评测（新版）iOS SDK 的 Expo 封装。
///
/// 只负责会话与音频搬运：凭证由 JS 运行时向服务器申请后传入，模块内不保存任何密钥；
/// 麦克风权限与 AVAudioSession 类别由 JS 侧（expo-audio）负责。
public final class ClassbuddySpeechModule: Module {
  private let session = SpeechSessionManager()

  public func definition() -> ModuleDefinition {
    Name("ClassbuddySpeech")

    Events("onSpeechResult", "onSpeechError", "onSpeechFinish", "onSpeechLog")

    AsyncFunction("start") { (config: SpeechStartConfig) in
      let emitter = SpeechEventEmitter(
        onResult: { [weak self] result in
          self?.sendEvent("onSpeechResult", ["result": result])
        },
        onError: { [weak self] code, message in
          self?.sendEvent("onSpeechError", ["code": code, "message": message])
        },
        onFinish: { [weak self] in
          self?.sendEvent("onSpeechFinish", [:])
        },
        onLog: { [weak self] message, level in
          self?.sendEvent("onSpeechLog", ["message": message, "level": level])
        }
      )
      try self.session.start(config: config, emitter: emitter)
    }

    /// 追加一段 16kHz/16bit/单声道小端 PCM（Base64 编码）。
    Function("feed") { (base64Pcm: String) in
      self.session.feed(base64Pcm: base64Pcm)
    }

    /// 请求结束评测；Promise 在 SDK 回调 onFinish/onError 后完成。
    AsyncFunction("stop") { (promise: Promise) in
      self.session.stop(promise: promise)
    }

    /// 取消当前评测；不等待结果且不再派发本轮错误。
    AsyncFunction("cancel") {
      self.session.cancel()
    }
  }
}
