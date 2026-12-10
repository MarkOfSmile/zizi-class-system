/**
 * 登录态持久化：SecureStore 为主、应用私有 JSON 文件为持久兜底。
 *
 * <p>Android SecureStore 偶发写入返回成功但未真正落盘；每次写入同时保存一份应用沙箱内文件，
 * 启动时读取全部候选并选择过期时间最晚的有效会话。</p>
 */
import { File, Paths } from 'expo-file-system';
import * as SecureStore from 'expo-secure-store';

const STORAGE_KEY = 'classbuddy.session.v1';
const SESSION_FILE = 'classbuddy-session.json';

export interface StoredSessionCandidate {
  source: 'secure' | 'file';
  raw: string;
}

function sessionFile(): File {
  return new File(Paths.document, SESSION_FILE);
}

async function readFileSession(): Promise<string | null> {
  try {
    const file = sessionFile();
    return file.exists ? await file.text() : null;
  } catch {
    return null;
  }
}

async function writeFileSession(raw: string): Promise<void> {
  const file = sessionFile();
  if (!file.exists) {
    file.create();
  }
  await file.write(raw);
}

/** 读取所有持久化候选；单个通道失败不影响另一通道。 */
export async function readStoredSessionCandidates(): Promise<StoredSessionCandidate[]> {
  const candidates: StoredSessionCandidate[] = [];
  try {
    const secureRaw = await SecureStore.getItemAsync(STORAGE_KEY);
    if (secureRaw) {
      candidates.push({ source: 'secure', raw: secureRaw });
    }
  } catch {
    // SecureStore 不可用或数据损坏时继续读文件兜底
  }
  const fileRaw = await readFileSession();
  if (fileRaw && !candidates.some((item) => item.raw === fileRaw)) {
    candidates.push({ source: 'file', raw: fileRaw });
  }
  return candidates;
}

/** 双写登录态；至少一个通道成功即视为已持久化。 */
export async function writeStoredSession(raw: string): Promise<void> {
  let persisted = false;
  try {
    await SecureStore.setItemAsync(STORAGE_KEY, raw);
    persisted = true;
  } catch {
    // 继续尝试文件兜底
  }
  try {
    await writeFileSession(raw);
    persisted = true;
  } catch {
    // SecureStore 成功时允许文件写入失败
  }
  if (!persisted) {
    throw new Error('登录态保存失败，请重试');
  }
}

/** 清除全部登录态副本。 */
export async function clearStoredSession(): Promise<void> {
  await SecureStore.deleteItemAsync(STORAGE_KEY).catch(() => undefined);
  try {
    const file = sessionFile();
    if (file.exists) {
      file.delete();
    }
  } catch {
    // 文件已不存在或存储不可用时无需阻断退出
  }
}
