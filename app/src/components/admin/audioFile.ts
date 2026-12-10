/**
 * 示范音频文件的格式、大小与 MIME 辅助。
 */
export const MAX_AUDIO_BYTES = 20 * 1024 * 1024;

export const AUDIO_FORMAT_MESSAGE = '仅支持 mp3、m4a、wav，单文件不超过 20MB';

const MIME_BY_EXTENSION: Record<string, string> = {
  mp3: 'audio/mpeg',
  m4a: 'audio/mp4',
  wav: 'audio/wav',
};

export function audioExtension(name: string): string {
  const index = name.lastIndexOf('.');
  return index >= 0 ? name.slice(index + 1).toLowerCase() : '';
}

/** 扩展名与大小均合法时返回 true；大小未知时交由后端继续校验。 */
export function isSupportedAudioFile(name: string, size?: number): boolean {
  const extension = audioExtension(name);
  if (!MIME_BY_EXTENSION[extension]) {
    return false;
  }
  if (size !== undefined && size > MAX_AUDIO_BYTES) {
    return false;
  }
  return true;
}

export function audioMimeType(name: string): string {
  return MIME_BY_EXTENSION[audioExtension(name)] ?? 'application/octet-stream';
}
