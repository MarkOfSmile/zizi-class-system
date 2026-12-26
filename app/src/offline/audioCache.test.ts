import { downloadToFile } from '../api/storage';
import {
  AUDIO_CACHE_MAX_BYTES,
  __resetAudioCacheForTests,
  findCachedAudio,
  getOrDownloadAudio,
  planAudioEvictions,
} from './audioCache';
import { memoryFileSystem } from './memoryFileSystem';

// eslint-disable-next-line @typescript-eslint/no-require-imports
jest.mock('expo-file-system', () => require('./memoryFileSystem').createMemoryFileSystemMock());

jest.mock('../api/storage', () => ({
  downloadToFile: jest.fn(),
}));

const downloadMock = downloadToFile as jest.Mock;
const MB = 1024 * 1024;
const AUDIO_DIR = 'file:///cache/classbuddy-offline/audio';
const INDEX_URI = `${AUDIO_DIR}/index.json`;

function linkFactory(size: number, name = 'v1.mp3') {
  return jest.fn(async () => ({ url: `https://cdn.example.com/${name}`, size }));
}

function succeedWith(size: number) {
  downloadMock.mockImplementationOnce(async (_url: string, dest: string) => {
    memoryFileSystem.setFile(dest, size);
    return { uri: dest, size };
  });
}

function readIndex(): { audioVersion: string; fileUri: string; size: number; lastUsedAt: number }[] {
  const content = memoryFileSystem.readFile(INDEX_URI);
  return content ? JSON.parse(content) : [];
}

describe('getOrDownloadAudio', () => {
  beforeEach(() => {
    memoryFileSystem.reset();
    __resetAudioCacheForTests();
    downloadMock.mockReset();
  });

  it('命中缓存后不再申请直链或下载', async () => {
    succeedWith(10);
    const link = linkFactory(10);
    const onProgress = jest.fn();

    const first = await getOrDownloadAudio('v1', link, onProgress);
    const second = await getOrDownloadAudio('v1', link);

    expect(link).toHaveBeenCalledTimes(1);
    expect(downloadMock).toHaveBeenCalledTimes(1);
    expect(second).toEqual(first);
    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/v1.mp3`)).toBe(true);
    expect(readIndex()).toHaveLength(1);
    await expect(findCachedAudio('v1')).resolves.toEqual(first);
    await expect(findCachedAudio('missing')).resolves.toBeNull();
  });

  it('缓存超过 300MB 时淘汰最久未使用的条目', async () => {
    succeedWith(200 * MB);
    await getOrDownloadAudio('v1', linkFactory(200 * MB, 'v1.mp3'));
    succeedWith(150 * MB);
    await getOrDownloadAudio('v2', linkFactory(150 * MB, 'v2.mp3'));

    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/v1.mp3`)).toBe(false);
    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/v2.mp3`)).toBe(true);
    expect(readIndex().map((entry) => entry.audioVersion)).toEqual(['v2']);
  });

  it('下载失败时删除半截文件，重试可成功', async () => {
    downloadMock.mockImplementationOnce(async (_url: string, dest: string) => {
      memoryFileSystem.setFile(dest, 5);
      throw new Error('network down');
    });

    await expect(getOrDownloadAudio('v9', linkFactory(10, 'v9.mp3'))).rejects.toThrow('network down');
    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/v9.mp3`)).toBe(false);
    expect(readIndex()).toHaveLength(0);

    succeedWith(10);
    await expect(getOrDownloadAudio('v9', linkFactory(10, 'v9.mp3'))).resolves.toEqual({
      uri: `${AUDIO_DIR}/v9.mp3`,
      size: 10,
    });
    expect(downloadMock).toHaveBeenCalledTimes(2);
    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/v9.mp3`)).toBe(true);
  });

  it('下载大小与直链不一致时判定失败并清理', async () => {
    downloadMock.mockImplementationOnce(async (_url: string, dest: string) => {
      memoryFileSystem.setFile(dest, 5);
      return { uri: dest, size: 5 };
    });

    await expect(getOrDownloadAudio('v3', linkFactory(10, 'v3.mp3'))).rejects.toThrow('音频下载不完整');
    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/v3.mp3`)).toBe(false);
  });

  it('直链没有文件名时按签名 URL 的 response-content-type 选择扩展名', async () => {
    succeedWith(10);
    const link = jest.fn(async () => ({
      url: 'https://cos.example.com/resource/abc?response-content-type=audio%2Fwav&sign=xyz',
      size: 10,
    }));

    const result = await getOrDownloadAudio('signed', link);

    expect(result.uri).toBe(`${AUDIO_DIR}/signed.wav`);
    expect(memoryFileSystem.hasFile(`${AUDIO_DIR}/signed.wav`)).toBe(true);
  });

  it('旧版无扩展名缓存会被忽略并重新下载为可播放文件', async () => {
    const brokenUri = `${AUDIO_DIR}/broken.audio`;
    memoryFileSystem.setFile(brokenUri, 10);
    const indexContent = JSON.stringify([{
      audioVersion: 'broken',
      fileUri: brokenUri,
      size: 10,
      lastUsedAt: 1,
    }]);
    memoryFileSystem.setFile(INDEX_URI, indexContent.length, indexContent);
    succeedWith(10);
    const link = linkFactory(10, 'broken.wav');

    const result = await getOrDownloadAudio('broken', link);

    expect(link).toHaveBeenCalledTimes(1);
    expect(memoryFileSystem.hasFile(brokenUri)).toBe(false);
    expect(result.uri).toBe(`${AUDIO_DIR}/broken.wav`);
  });

  it('同一版本并发请求合并为一次下载', async () => {
    let finish!: () => void;
    downloadMock.mockImplementationOnce((_url: string, dest: string) => (
      new Promise((resolve) => {
        finish = () => {
          memoryFileSystem.setFile(dest, 10);
          resolve({ uri: dest, size: 10 });
        };
      })
    ));
    const link = linkFactory(10);

    const first = getOrDownloadAudio('v4', link);
    const second = getOrDownloadAudio('v4', link);
    await new Promise((resolve) => setTimeout(resolve, 0));
    expect(downloadMock).toHaveBeenCalledTimes(1);
    finish();

    const [left, right] = await Promise.all([first, second]);
    expect(left).toEqual(right);
    expect(link).toHaveBeenCalledTimes(1);
  });
});

describe('planAudioEvictions', () => {
  it('按最近使用时间从旧到新淘汰，并保护本次刚下载的版本', () => {
    const entries = [
      { audioVersion: 'old', fileUri: 'file:///old', size: 200 * MB, lastUsedAt: 1 },
      { audioVersion: 'new', fileUri: 'file:///new', size: 150 * MB, lastUsedAt: 2 },
      { audioVersion: 'current', fileUri: 'file:///current', size: 10 * MB, lastUsedAt: 3 },
    ];
    expect(planAudioEvictions(entries, AUDIO_CACHE_MAX_BYTES, 'current')).toEqual(['old']);
    expect(planAudioEvictions(entries, 1024 * MB)).toEqual([]);
  });
});
