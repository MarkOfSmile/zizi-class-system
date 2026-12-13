/**
 * 评测凭证获取与缓存。
 *
 * <p>凭证由服务器签发：本地开发与联调使用腾讯模式，带 STS 临时凭证与评测参数；
 * mock 只有 `mode`，仅供自动化测试。距过期不足 5 分钟时重新申请；申请失败直接抛错，
 * 由页面提示重试。凭证只保存在内存，不写任何持久存储。</p>
 */
import { fetchSpeechCredential } from '../../api/speech';
import type { SpeechCredential } from './types';

/** 凭证提前刷新窗口：5 分钟。 */
const REFRESH_WINDOW_MS = 5 * 60 * 1000;

let cachedCredential: SpeechCredential | null = null;
let pendingRequest: Promise<SpeechCredential> | null = null;

function isFresh(credential: SpeechCredential, now: number): boolean {
  // mock 没有过期时间，进程内一直可用。
  if (credential.mode === 'mock') {
    return true;
  }
  if (!credential.expiredAt) {
    return false;
  }
  const expiresAt = Date.parse(credential.expiredAt);
  if (!Number.isFinite(expiresAt)) {
    return false;
  }
  return expiresAt - now > REFRESH_WINDOW_MS;
}

/** 腾讯模式需要的凭证字段是否齐全。 */
export function isCredentialComplete(credential: SpeechCredential): boolean {
  if (credential.mode === 'mock') {
    return true;
  }
  return Boolean(credential.appId && credential.secretId && credential.secretKey);
}

/**
 * 取一次可用凭证；命中缓存时同步返回，否则请求服务器。
 *
 * <p>并发调用共用同一个请求，避免同时点多个录音入口时重复申请触发限流。</p>
 */
export async function getSpeechCredential(): Promise<SpeechCredential> {
  const now = Date.now();
  if (cachedCredential && isFresh(cachedCredential, now)) {
    return cachedCredential;
  }
  if (!pendingRequest) {
    pendingRequest = fetchSpeechCredential()
      .then((credential) => {
        cachedCredential = credential;
        return credential;
      })
      .finally(() => {
        pendingRequest = null;
      });
  }
  return pendingRequest;
}

/** 清空凭证缓存；退出登录或测试使用。 */
export function clearSpeechCredentialCache(): void {
  cachedCredential = null;
  pendingRequest = null;
}
