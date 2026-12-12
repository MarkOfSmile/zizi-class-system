import { fetchSpeechCredential } from '../../api/speech';
import { clearSpeechCredentialCache, getSpeechCredential } from './credentials';
import type { SpeechCredential } from './types';

jest.mock('../../api/speech', () => ({
  fetchSpeechCredential: jest.fn(),
}));

const mockedFetch = fetchSpeechCredential as jest.MockedFunction<typeof fetchSpeechCredential>;

const NOW = new Date('2026-12-12T00:00:00.000Z');

function tencentCredential(expiresInMs: number): SpeechCredential {
  return {
    mode: 'tencent',
    appId: 'app',
    secretId: 'secret-id',
    secretKey: 'secret-key',
    token: 'token',
    expiredAt: new Date(NOW.getTime() + expiresInMs).toISOString(),
    engineType: '16k_en',
    evalMode: 1,
  };
}

describe('getSpeechCredential', () => {
  beforeEach(() => {
    jest.useFakeTimers();
    jest.setSystemTime(NOW);
    clearSpeechCredentialCache();
    mockedFetch.mockReset();
  });

  afterEach(() => {
    jest.useRealTimers();
  });

  it('mock 模式在进程内复用缓存', async () => {
    mockedFetch.mockResolvedValue({ mode: 'mock' });

    const first = await getSpeechCredential();
    const second = await getSpeechCredential();

    expect(first).toEqual({ mode: 'mock' });
    expect(second).toBe(first);
    expect(mockedFetch).toHaveBeenCalledTimes(1);
  });

  it('腾讯模式距过期超过 5 分钟时复用缓存', async () => {
    mockedFetch.mockResolvedValue(tencentCredential(10 * 60 * 1000));

    await getSpeechCredential();
    await getSpeechCredential();

    expect(mockedFetch).toHaveBeenCalledTimes(1);
  });

  it('腾讯模式距过期不足 5 分钟时重新申请', async () => {
    mockedFetch.mockResolvedValue(tencentCredential(10 * 60 * 1000));

    await getSpeechCredential();
    jest.setSystemTime(new Date(NOW.getTime() + 6 * 60 * 1000));
    const refreshed = await getSpeechCredential();

    expect(mockedFetch).toHaveBeenCalledTimes(2);
    expect(refreshed.mode).toBe('tencent');
  });

  it('腾讯模式缺少过期时间时每次重新申请', async () => {
    const credential = tencentCredential(10 * 60 * 1000);
    delete credential.expiredAt;
    mockedFetch.mockResolvedValue(credential);

    await getSpeechCredential();
    await getSpeechCredential();

    expect(mockedFetch).toHaveBeenCalledTimes(2);
  });

  it('申请失败直接抛错且不缓存，下次重新申请', async () => {
    mockedFetch.mockRejectedValueOnce(new Error('服务不可用'));
    await expect(getSpeechCredential()).rejects.toThrow('服务不可用');

    mockedFetch.mockResolvedValueOnce({ mode: 'mock' });
    await expect(getSpeechCredential()).resolves.toEqual({ mode: 'mock' });
    expect(mockedFetch).toHaveBeenCalledTimes(2);
  });

  it('并发调用共用同一个请求', async () => {
    mockedFetch.mockResolvedValue({ mode: 'mock' });

    const [first, second] = await Promise.all([
      getSpeechCredential(),
      getSpeechCredential(),
    ]);

    expect(first).toBe(second);
    expect(mockedFetch).toHaveBeenCalledTimes(1);
  });

  it('清空缓存后重新申请', async () => {
    mockedFetch.mockResolvedValue({ mode: 'mock' });

    await getSpeechCredential();
    clearSpeechCredentialCache();
    await getSpeechCredential();

    expect(mockedFetch).toHaveBeenCalledTimes(2);
  });
});
