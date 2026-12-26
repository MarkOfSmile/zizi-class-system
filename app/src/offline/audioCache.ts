/**
 * 示范音频本地缓存：按音频版本存文件，索引记录版本、文件地址、大小与最近使用时间。
 *
 * <p>缓存总量上限 300MB，超限淘汰最久未使用的条目；缓存目录位于系统缓存区，
 * 被系统清理后下次使用会重新下载。签名直链只在下载时申请，不写入索引。</p>
 */
import { Directory, File, Paths } from 'expo-file-system';
import { downloadToFile } from '../api/storage';

/** 音频缓存总量上限。 */
export const AUDIO_CACHE_MAX_BYTES = 300 * 1024 * 1024;

export interface AudioCacheEntry {
  audioVersion: string;
  /** 本地缓存文件地址 */
  fileUri: string;
  size: number;
  lastUsedAt: number;
}

export interface AudioCacheLink {
  url: string;
  /** 后端 Long 序列化为字符串；兼容数字 */
  size?: number | string | null;
  contentType?: string | null;
  /** 原始文件名；优先用它决定缓存文件扩展名 */
  fileName?: string | null;
}

export type AudioLinkFactory = () => Promise<AudioCacheLink>;

export interface CachedAudio {
  uri: string;
  size: number;
}

interface PendingDownload {
  promise: Promise<CachedAudio>;
  listeners: Set<(percent: number) => void>;
}

const pendingDownloads = new Map<string, PendingDownload>();
let indexQueue: Promise<void> = Promise.resolve();

function cacheDirectory(): Directory {
  const directory = new Directory(Paths.cache, 'classbuddy-offline', 'audio');
  if (!directory.exists) {
    directory.create({ intermediates: true, idempotent: true });
  }
  return directory;
}

function indexFile(): File {
  return new File(cacheDirectory(), 'index.json');
}

function sanitizeVersion(version: string): string {
  return version.replace(/[^a-zA-Z0-9._-]/g, '_').slice(0, 120) || 'audio';
}

const AUDIO_EXTENSIONS = ['mp3', 'm4a', 'wav', 'aac', 'mp4'];

function normalizeExtension(value: string | null | undefined): string | null {
  const extension = value?.toLowerCase();
  return extension && AUDIO_EXTENSIONS.includes(extension) ? extension : null;
}

function contentTypeFromUrl(url: string): string | null {
  const match = /[?&]response-content-type=([^&]+)/i.exec(url);
  if (!match) {
    return null;
  }
  try {
    return decodeURIComponent(match[1]);
  } catch {
    return null;
  }
}

function extensionFromContentType(contentType: string | null | undefined): string | null {
  if (!contentType) {
    return null;
  }
  const type = contentType.toLowerCase().split(';')[0].trim();
  if (type === 'audio/mpeg' || type === 'audio/mp3') {
    return 'mp3';
  }
  if (type === 'audio/mp4' || type === 'audio/x-m4a' || type === 'audio/m4a') {
    return 'm4a';
  }
  if (type === 'audio/wav' || type === 'audio/x-wav' || type === 'audio/wave') {
    return 'wav';
  }
  if (type === 'audio/aac') {
    return 'aac';
  }
  return null;
}

function audioExtension(link: AudioCacheLink): string {
  const fromName = normalizeExtension(link.fileName?.match(/\.([a-z0-9]{2,5})$/i)?.[1]);
  if (fromName) {
    return fromName;
  }
  const fromUrl = normalizeExtension(link.url.split('?')[0].match(/\.([a-z0-9]{2,5})$/i)?.[1]);
  if (fromUrl) {
    return fromUrl;
  }
  return extensionFromContentType(link.contentType)
    ?? extensionFromContentType(contentTypeFromUrl(link.url))
    ?? 'mp3';
}

function hasPlayableExtension(uri: string): boolean {
  const clean = uri.split('?')[0];
  const dot = clean.lastIndexOf('.');
  const slash = clean.lastIndexOf('/');
  return dot > slash && normalizeExtension(clean.slice(dot + 1)) !== null;
}

function isEntry(value: unknown): value is AudioCacheEntry {
  if (typeof value !== 'object' || value === null) {
    return false;
  }
  const record = value as Record<string, unknown>;
  return typeof record.audioVersion === 'string'
    && typeof record.fileUri === 'string'
    && typeof record.size === 'number'
    && typeof record.lastUsedAt === 'number';
}

function deleteQuietly(uri: string): void {
  try {
    const file = new File(uri);
    if (file.exists) {
      file.delete();
    }
  } catch {
    // 删除失败不影响索引更新
  }
}

function entryStillValid(entry: AudioCacheEntry): boolean {
  try {
    const file = new File(entry.fileUri);
    if (!file.exists) {
      return false;
    }
    if (!hasPlayableExtension(entry.fileUri) || file.size !== entry.size) {
      deleteQuietly(entry.fileUri);
      return false;
    }
    return true;
  } catch {
    return false;
  }
}

async function loadIndex(): Promise<AudioCacheEntry[]> {
  try {
    const file = indexFile();
    if (!file.exists) {
      return [];
    }
    const parsed: unknown = JSON.parse(await file.text());
    if (!Array.isArray(parsed)) {
      return [];
    }
    return parsed.filter(isEntry).filter(entryStillValid);
  } catch {
    return [];
  }
}

async function saveIndex(entries: AudioCacheEntry[]): Promise<void> {
  await indexFile().write(JSON.stringify(entries));
}

/** 串行执行索引读改写，避免并发下载同时写坏索引。 */
function withIndex<T>(task: (entries: AudioCacheEntry[]) => Promise<T>): Promise<T> {
  const run = indexQueue.then(async () => task(await loadIndex()));
  indexQueue = run.then(
    () => undefined,
    () => undefined,
  );
  return run;
}

/**
 * 计算超出上限时需要淘汰的音频版本，按最近使用时间从旧到新，保护本次刚下载的版本。
 */
export function planAudioEvictions(
  entries: AudioCacheEntry[],
  maxBytes: number,
  keepVersion?: string,
): string[] {
  let total = entries.reduce((sum, entry) => sum + entry.size, 0);
  if (total <= maxBytes) {
    return [];
  }
  const candidates = entries
    .filter((entry) => entry.audioVersion !== keepVersion)
    .sort((left, right) => left.lastUsedAt - right.lastUsedAt);
  const evicted: string[] = [];
  for (const candidate of candidates) {
    if (total <= maxBytes) {
      break;
    }
    evicted.push(candidate.audioVersion);
    total -= candidate.size;
  }
  return evicted;
}

async function insertEntry(entry: AudioCacheEntry): Promise<void> {
  await withIndex(async (entries) => {
    const next = entries
      .filter((item) => item.audioVersion !== entry.audioVersion)
      .concat(entry);
    const evicted = planAudioEvictions(next, AUDIO_CACHE_MAX_BYTES, entry.audioVersion);
    evicted.forEach((version) => {
      const victim = next.find((item) => item.audioVersion === version);
      if (victim) {
        deleteQuietly(victim.fileUri);
      }
    });
    const kept = next.filter((item) => !evicted.includes(item.audioVersion));
    await saveIndex(kept);
  });
}

async function touchEntry(audioVersion: string): Promise<void> {
  await withIndex(async (entries) => {
    const target = entries.find((entry) => entry.audioVersion === audioVersion);
    if (!target) {
      return;
    }
    target.lastUsedAt = Date.now();
    await saveIndex(entries);
  });
}

async function readCachedEntry(audioVersion: string): Promise<AudioCacheEntry | null> {
  const entries = await loadIndex();
  const entry = entries.find((item) => item.audioVersion === audioVersion);
  if (!entry) {
    return null;
  }
  // 最近使用时间异步落盘，不阻塞播放；写失败不影响本次命中。
  void touchEntry(audioVersion).catch(() => undefined);
  return entry;
}

async function downloadAndStore(
  audioVersion: string,
  linkFactory: AudioLinkFactory,
  listeners: Set<(percent: number) => void>,
): Promise<CachedAudio> {
  const link = await linkFactory();
  const destination = new File(cacheDirectory(), `${sanitizeVersion(audioVersion)}.${audioExtension(link)}`);
  try {
    const downloaded = await downloadToFile(link.url, destination.uri, (percent) => {
      listeners.forEach((listener) => listener(percent));
    });
    const expectedSize = link.size === undefined || link.size === null || link.size === ''
      ? null
      : Number(link.size);
    if (expectedSize !== null
      && Number.isFinite(expectedSize)
      && expectedSize > 0
      && downloaded.size !== expectedSize) {
      throw new Error('音频下载不完整，请重试');
    }
    const entry: AudioCacheEntry = {
      audioVersion,
      fileUri: downloaded.uri,
      size: downloaded.size,
      lastUsedAt: Date.now(),
    };
    await insertEntry(entry).catch(() => undefined);
    return { uri: downloaded.uri, size: downloaded.size };
  } catch (error) {
    deleteQuietly(destination.uri);
    throw error;
  }
}

/** 只查本地缓存，不申请直链；用于页面在展示下载进度前判断是否需要下载。 */
export async function findCachedAudio(audioVersion: string): Promise<CachedAudio | null> {
  const version = audioVersion.trim();
  if (!version) {
    return null;
  }
  const entry = await readCachedEntry(version);
  return entry ? { uri: entry.fileUri, size: entry.size } : null;
}

/**
 * 取指定版本的本地音频；未命中时申请直链并下载。
 *
 * <p>同一版本的并发请求合并为一次下载，进度会广播给所有调用方。</p>
 */
export async function getOrDownloadAudio(
  audioVersion: string,
  linkFactory: AudioLinkFactory,
  onProgress?: (percent: number) => void,
): Promise<CachedAudio> {
  const version = audioVersion.trim();
  if (!version) {
    throw new Error('音频版本缺失');
  }
  const cached = await readCachedEntry(version);
  if (cached) {
    return { uri: cached.fileUri, size: cached.size };
  }
  const pending = pendingDownloads.get(version);
  if (pending) {
    if (onProgress) {
      pending.listeners.add(onProgress);
    }
    return pending.promise;
  }
  const listeners = new Set<(percent: number) => void>();
  if (onProgress) {
    listeners.add(onProgress);
  }
  const promise = downloadAndStore(version, linkFactory, listeners)
    .finally(() => {
      pendingDownloads.delete(version);
    });
  pendingDownloads.set(version, { promise, listeners });
  return promise;
}

/** 仅供单元测试重置内存态。 */
export function __resetAudioCacheForTests(): void {
  pendingDownloads.clear();
  indexQueue = Promise.resolve();
}
