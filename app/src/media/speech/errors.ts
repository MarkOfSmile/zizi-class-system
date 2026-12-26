/**
 * 评测错误类型与用户文案。
 *
 * <p>页面用 `speechErrorMessage` 展示提示，用 `isSpeechCanceled` 区分「主动取消」
 * （例如离开页面）与真正的失败，避免取消时弹错误提示。</p>
 */

/** 腾讯 SDK 的取消错误码 SOECANCELERROR。 */
export const SPEECH_CANCELED_CODE = 2005;

export type SpeechErrorKind =
  | 'unsupported'
  | 'permission'
  | 'no-speech'
  | 'service'
  | 'canceled'
  | 'session';

/** 评测层统一错误；`code` 保留腾讯原始错误码（如有）。 */
export class SpeechError extends Error {
  readonly kind: SpeechErrorKind;
  readonly code?: number | string;

  constructor(kind: SpeechErrorKind, message: string, code?: number | string) {
    super(message);
    this.name = 'SpeechError';
    this.kind = kind;
    this.code = code;
  }
}

function codeOf(error: unknown): unknown {
  if (typeof error !== 'object' || error === null) {
    return undefined;
  }
  return (error as { code?: unknown }).code;
}

/** 是否为腾讯 SDK 的取消错误。 */
export function isSpeechCanceled(error: unknown): boolean {
  if (error instanceof SpeechError) {
    return error.kind === 'canceled' || error.code === SPEECH_CANCELED_CODE;
  }
  const code = codeOf(error);
  if (code === SPEECH_CANCELED_CODE || code === String(SPEECH_CANCELED_CODE)) {
    return true;
  }
  if (typeof code === 'string' && code.toUpperCase().includes('SOECANCELERROR')) {
    return true;
  }
  return false;
}

/** 把评测错误转成页面提示文案。 */
export function speechErrorMessage(error: unknown): string {
  if (isSpeechCanceled(error)) {
    return '没听清，再试一次';
  }
  if (error instanceof SpeechError) {
    switch (error.kind) {
      case 'unsupported':
        return '当前设备暂不支持朗读评测';
      case 'permission':
        return '请在系统设置中允许使用麦克风后重试';
      case 'no-speech':
        return '没听清，再试一次';
      default:
        return '评分服务暂时不可用，请重试';
    }
  }
  if (error instanceof Error && error.message.includes('暂不支持')) {
    return '当前设备暂不支持朗读评测';
  }
  return '评分服务暂时不可用，请重试';
}
