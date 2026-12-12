/**
 * 资源版本核对与文字缓存。
 *
 * <p>课本列表、课文列表、课文详情三类只读接口按资源版本缓存为本地 JSON：
 * 版本一致且缓存存在时直接返回缓存；版本变化重新请求并覆盖；核对失败时
 * 有缓存沿用缓存，无缓存则抛出。版本核对 10 秒内重复调用共享同一次请求。</p>
 */
import { Directory, File, Paths } from 'expo-file-system';
import { ApiError, request } from '../api/client';

/** 版本核对结果在内存中的复用窗口。 */
export const RESOURCE_VERSION_TTL_MS = 10_000;

/** 进入文字缓存的接口类型。 */
export type TextCacheKind = 'textbook-list' | 'textbook-lessons' | 'lesson-detail';

/** 缓存键由接口类型与业务 id 组成。 */
export function textCacheKey(kind: TextCacheKind, id: string): string {
  return `${kind}:${id}`;
}

interface TextCacheEnvelope<T> {
  version: string;
  savedAt: number;
  data: T;
}

let versionCache: { version: string; fetchedAt: number } | null = null;
let versionInFlight: Promise<string> | null = null;
const textInFlight = new Map<string, Promise<unknown>>();

function sanitizeFileName(value: string): string {
  const safe = value.replace(/[^a-zA-Z0-9._-]/g, '_');
  return safe.slice(0, 120) || 'entry';
}

function textCacheFile(kind: TextCacheKind, id: string): File {
  const directory = new Directory(Paths.cache, 'classbuddy-offline', 'text');
  if (!directory.exists) {
    directory.create({ intermediates: true, idempotent: true });
  }
  return new File(directory, `${sanitizeFileName(textCacheKey(kind, id))}.json`);
}

function isEnvelope(value: unknown): value is TextCacheEnvelope<unknown> {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const record = value as Record<string, unknown>;
  return typeof record.version === 'string' && 'data' in record;
}

async function readTextCache<T>(kind: TextCacheKind, id: string): Promise<TextCacheEnvelope<T> | null> {
  try {
    const file = textCacheFile(kind, id);
    if (!file.exists) {
      return null;
    }
    const parsed: unknown = JSON.parse(await file.text());
    if (!isEnvelope(parsed)) {
      file.delete();
      return null;
    }
    return parsed as TextCacheEnvelope<T>;
  } catch {
    return null;
  }
}

async function writeTextCache<T>(
  kind: TextCacheKind,
  id: string,
  version: string,
  data: T,
): Promise<void> {
  const file = textCacheFile(kind, id);
  const envelope: TextCacheEnvelope<T> = { version, savedAt: Date.now(), data };
  await file.write(JSON.stringify(envelope));
}

/**
 * 核对并对齐资源版本号；10 秒内重复调用复用上一次结果，并发的首次请求共享同一次网络调用。
 */
export async function fetchResourceVersion(): Promise<string> {
  const now = Date.now();
  if (versionCache && now - versionCache.fetchedAt < RESOURCE_VERSION_TTL_MS) {
    return versionCache.version;
  }
  if (versionInFlight) {
    return versionInFlight;
  }
  const pending = request<{ version: string }>('/api/v1/resources/version')
    .then((payload) => {
      if (!payload || typeof payload.version !== 'string' || payload.version.length === 0) {
        throw new ApiError('-2', '服务响应异常，请稍后重试');
      }
      versionCache = { version: payload.version, fetchedAt: Date.now() };
      return payload.version;
    })
    .finally(() => {
      versionInFlight = null;
    });
  versionInFlight = pending;
  return pending;
}

/**
 * 读取三类只读接口的缓存；版本一致直接命中，版本变化重新请求并覆盖。
 *
 * @throws 无缓存且版本核对失败时抛出核对错误；有缓存时沿用缓存。
 */
export async function ensureTextCache<T>(
  kind: TextCacheKind,
  id: string,
  fetcher: () => Promise<T>,
): Promise<T> {
  const key = textCacheKey(kind, id);
  const running = textInFlight.get(key);
  if (running) {
    return running as Promise<T>;
  }
  const promise = (async () => {
    const cached = await readTextCache<T>(kind, id);
    let version: string;
    try {
      version = await fetchResourceVersion();
    } catch (error) {
      if (cached) {
        return cached.data;
      }
      throw error;
    }
    if (cached && cached.version === version) {
      return cached.data;
    }
    const data = await fetcher();
    try {
      await writeTextCache(kind, id, version, data);
    } catch {
      // 缓存写入失败不影响本次数据返回，下次进入页面会重新请求。
    }
    return data;
  })();
  textInFlight.set(key, promise);
  try {
    return await promise;
  } finally {
    textInFlight.delete(key);
  }
}

/** 仅供单元测试重置内存态。 */
export function __resetResourceVersionForTests(): void {
  versionCache = null;
  versionInFlight = null;
  textInFlight.clear();
}
