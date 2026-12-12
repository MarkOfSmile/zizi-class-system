import { request } from '../api/client';
import { memoryFileSystem } from './memoryFileSystem';
import {
  __resetResourceVersionForTests,
  ensureTextCache,
} from './resourceCache';

// eslint-disable-next-line @typescript-eslint/no-require-imports
jest.mock('expo-file-system', () => require('./memoryFileSystem').createMemoryFileSystemMock());

jest.mock('../api/client', () => ({
  request: jest.fn(),
  ApiError: class ApiError extends Error {
    readonly code: string;

    constructor(code: string, message: string) {
      super(message);
      this.name = 'ApiError';
      this.code = code;
    }
  },
}));

const requestMock = request as jest.Mock;

describe('ensureTextCache', () => {
  beforeEach(() => {
    memoryFileSystem.reset();
    __resetResourceVersionForTests();
    requestMock.mockReset();
  });

  it('版本一致时直接返回缓存，只核对一次版本', async () => {
    requestMock.mockResolvedValueOnce({ version: 'v1' });
    const fetcher = jest.fn(async () => ({ items: ['a'] }));

    await expect(ensureTextCache('textbook-list', 'all', fetcher)).resolves.toEqual({ items: ['a'] });
    await expect(ensureTextCache('textbook-list', 'all', fetcher)).resolves.toEqual({ items: ['a'] });

    expect(fetcher).toHaveBeenCalledTimes(1);
    expect(requestMock).toHaveBeenCalledTimes(1);
  });

  it('版本变化时重新请求并覆盖缓存', async () => {
    requestMock.mockResolvedValueOnce({ version: 'v1' });
    await ensureTextCache('textbook-lessons', 't1', async () => ({ items: ['a'] }));

    __resetResourceVersionForTests();
    requestMock.mockResolvedValueOnce({ version: 'v2' });
    const fetcher = jest.fn(async () => ({ items: ['a', 'b'] }));
    await expect(ensureTextCache('textbook-lessons', 't1', fetcher)).resolves.toEqual({
      items: ['a', 'b'],
    });

    const staleFetcher = jest.fn(async () => ({ items: [] }));
    await expect(ensureTextCache('textbook-lessons', 't1', staleFetcher)).resolves.toEqual({
      items: ['a', 'b'],
    });
    expect(staleFetcher).not.toHaveBeenCalled();
  });

  it('版本核对失败但本地有缓存时沿用缓存', async () => {
    requestMock.mockResolvedValueOnce({ version: 'v1' });
    await ensureTextCache('lesson-detail', 'l1', async () => ({ items: ['cached'] }));

    __resetResourceVersionForTests();
    requestMock.mockRejectedValueOnce(new Error('网络连接失败'));
    const fetcher = jest.fn(async () => ({ items: [] }));
    await expect(ensureTextCache('lesson-detail', 'l1', fetcher)).resolves.toEqual({
      items: ['cached'],
    });
    expect(fetcher).not.toHaveBeenCalled();
  });

  it('版本核对失败且无缓存时抛出', async () => {
    requestMock.mockRejectedValueOnce(new Error('网络连接失败'));
    const fetcher = jest.fn(async () => ({ items: [] }));

    await expect(ensureTextCache('textbook-list', 'grade-3', fetcher)).rejects.toThrow('网络连接失败');
    expect(fetcher).not.toHaveBeenCalled();
  });

  it('不同缓存键互不影响', async () => {
    requestMock.mockResolvedValue({ version: 'v1' });
    const grade1 = jest.fn(async () => ({ items: ['g1'] }));
    const grade2 = jest.fn(async () => ({ items: ['g2'] }));

    await expect(ensureTextCache('textbook-list', 'grade-1', grade1)).resolves.toEqual({ items: ['g1'] });
    await expect(ensureTextCache('textbook-list', 'grade-2', grade2)).resolves.toEqual({ items: ['g2'] });
    expect(grade1).toHaveBeenCalledTimes(1);
    expect(grade2).toHaveBeenCalledTimes(1);
  });
});
