/**
 * 纯 JS 的 Base64 编码。
 *
 * <p>React Native 运行时没有 Buffer，也没有稳定的 btoa；PCM 每次约 3KB，
 * 这里直接编码即可，不额外引入依赖。</p>
 */
const BASE64_ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';

/** 把字节数组编码为 Base64 字符串。 */
export function bytesToBase64(bytes: Uint8Array): string {
  if (bytes.length === 0) {
    return '';
  }
  const chunks: string[] = [];
  let index = 0;
  for (; index + 2 < bytes.length; index += 3) {
    const value = (bytes[index] << 16) | (bytes[index + 1] << 8) | bytes[index + 2];
    chunks.push(
      BASE64_ALPHABET[(value >> 18) & 0x3f]
        + BASE64_ALPHABET[(value >> 12) & 0x3f]
        + BASE64_ALPHABET[(value >> 6) & 0x3f]
        + BASE64_ALPHABET[value & 0x3f],
    );
  }
  const remaining = bytes.length - index;
  if (remaining === 1) {
    const value = bytes[index] << 16;
    chunks.push(
      BASE64_ALPHABET[(value >> 18) & 0x3f]
        + BASE64_ALPHABET[(value >> 12) & 0x3f]
        + '==',
    );
  } else if (remaining === 2) {
    const value = (bytes[index] << 16) | (bytes[index + 1] << 8);
    chunks.push(
      BASE64_ALPHABET[(value >> 18) & 0x3f]
        + BASE64_ALPHABET[(value >> 12) & 0x3f]
        + BASE64_ALPHABET[(value >> 6) & 0x3f]
        + '=',
    );
  }
  return chunks.join('');
}
