import Foundation
import QCloudSOE

/// 线程安全的 PCM 环形缓冲。
///
/// JS 侧通过 `feed` 持续追加 16kHz/16bit/单声道小端 PCM；SDK 在自己的线程里按
/// `read:ms` 取走数据。缓冲不足时立即返回已缓存字节，绝不阻塞主线程。
final class SpeechPcmBuffer {
  /// 最多缓存约 10 秒音频：16000Hz × 2 字节 × 10 秒。
  private static let defaultCapacity = 16000 * 2 * 10

  private let lock = NSLock()
  private let capacity: Int
  private var storage = Data()

  init(capacity: Int = SpeechPcmBuffer.defaultCapacity) {
    self.capacity = max(capacity, 16000 * 2)
  }

  /// 追加一块 PCM；超过容量时丢弃最旧的数据，避免长时间停留导致内存膨胀。
  func append(_ chunk: Data) {
    guard !chunk.isEmpty else {
      return
    }
    lock.lock()
    defer { lock.unlock() }
    storage.append(chunk)
    let overflow = storage.count - capacity
    if overflow > 0 {
      storage.removeFirst(overflow)
    }
  }

  /// 按 SDK 要求读取 `ms` 毫秒的数据（`ms * 16 * 2` 字节）。
  ///
  /// - `ms > 0`：最多读取 `ms * 16 * 2` 字节，数据不足时返回已缓冲部分。
  /// - `ms < 0`：一次性模式，返回全部已缓冲数据并清空。
  /// - `ms == 0`：返回空数据。
  func read(ms: Int32) -> Data {
    lock.lock()
    defer { lock.unlock() }
    if ms < 0 {
      let all = storage
      storage.removeAll(keepingCapacity: true)
      return all
    }
    guard ms > 0, !storage.isEmpty else {
      return Data()
    }
    let wanted = Int(ms) * 16 * 2
    let count = min(wanted, storage.count)
    let chunk = Data(storage.prefix(count))
    storage.removeFirst(count)
    return chunk
  }

  func clear() {
    lock.lock()
    defer { lock.unlock() }
    storage.removeAll(keepingCapacity: true)
  }
}

/// 由 JS 持续喂入 PCM 的数据源。
///
/// `empty` 恒为 false：评测何时结束由 JS 调 `stop` 决定，SDK 不会因为暂时没有新数据
/// 就提前结束会话。
final class SpeechPcmDataSource: NSObject, TAIOralDataSource {
  let buffer: SpeechPcmBuffer

  init(buffer: SpeechPcmBuffer) {
    self.buffer = buffer
  }

  func start() -> Error? {
    nil
  }

  func stop() -> Error? {
    nil
  }

  func read(_ ms: Int32, error: NSErrorPointer) -> Data {
    buffer.read(ms: ms)
  }

  func empty() -> Bool {
    false
  }
}
