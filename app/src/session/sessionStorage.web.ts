/**
 * 登录态持久化（Web 预览）：localStorage 单副本读写。
 *
 * <p>仅用于开发期 Expo Web 预览；浏览器无 SecureStore/文件沙箱。读写失败一律静默，
 * 不影响页面继续使用内存中的登录态。</p>
 */
const STORAGE_KEY = 'classbuddy.session.v1';

export interface StoredSessionCandidate {
  source: 'secure' | 'file';
  raw: string;
}

function browserStorage(): Storage | null {
  try {
    return typeof localStorage === 'undefined' ? null : localStorage;
  } catch {
    return null;
  }
}

/** 读取登录态；localStorage 不可用或读取失败时返回空候选。 */
export async function readStoredSessionCandidates(): Promise<StoredSessionCandidate[]> {
  try {
    const raw = browserStorage()?.getItem(STORAGE_KEY);
    return raw ? [{ source: 'secure', raw }] : [];
  } catch {
    return [];
  }
}

/** 写入登录态；失败静默。 */
export async function writeStoredSession(raw: string): Promise<void> {
  try {
    browserStorage()?.setItem(STORAGE_KEY, raw);
  } catch {
    // 浏览器禁用存储或配额不足时不影响本次会话
  }
}

/** 清除登录态；失败静默。 */
export async function clearStoredSession(): Promise<void> {
  try {
    browserStorage()?.removeItem(STORAGE_KEY);
  } catch {
    // 存储不可用时无需阻断退出
  }
}
