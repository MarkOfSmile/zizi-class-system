import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { loadSession, saveSession } from '../auth/session';
import {
  ApiError,
  request,
  requestPage,
  resolveStorageUrl,
  setUnauthorizedHandler,
} from './client';

function jsonResponse(body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status: 200,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('api client', () => {
  beforeEach(() => {
    window.localStorage.clear();
    setUnauthorizedHandler(null);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    setUnauthorizedHandler(null);
  });

  it('unwraps success data and sends bearer token', async () => {
    saveSession({ token: 'token-1', expiresIn: 3600, username: 'admin' });
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ code: '200', message: 'success', data: { id: '1' } }),
    );
    vi.stubGlobal('fetch', fetchMock);

    await expect(request('/api/v1/web-admin/users')).resolves.toEqual({ id: '1' });
    const init = fetchMock.mock.calls[0][1] as RequestInit;
    expect((init.headers as Record<string, string>).Authorization).toBe('Bearer token-1');
  });

  it('throws ApiError with backend code and message', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      jsonResponse({ code: '11007', message: '该用户名下有班级，请先删除班级', data: null }),
    ));

    await expect(request('/api/v1/web-admin/users/1')).rejects.toMatchObject({
      code: '11007',
      message: '该用户名下有班级，请先删除班级',
    });
  });

  it('clears session and calls unauthorized handler on 303', async () => {
    saveSession({ token: 'token-1', expiresIn: 3600, username: 'admin' });
    const handler = vi.fn();
    setUnauthorizedHandler(handler);
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      jsonResponse({ code: '303', message: '登录凭证无效，请重新登录', data: null }),
    ));

    await expect(request('/api/v1/web-admin/users')).rejects.toBeInstanceOf(ApiError);
    expect(loadSession()).toBeNull();
    expect(handler).toHaveBeenCalledTimes(1);
  });

  it('returns page records and pageParam', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      jsonResponse({
        code: '200',
        message: 'success',
        data: [{ id: '1' }],
        pageParam: { pageNumber: 1, pageSize: 10, total: 1, totalPage: 1 },
      }),
    ));

    const result = await requestPage('/api/v1/web-admin/users');
    expect(result.records).toEqual([{ id: '1' }]);
    expect(result.pageParam?.total).toBe(1);
  });

  it('keeps same-origin and absolute storage urls unchanged', () => {
    expect(resolveStorageUrl('/api/v1/storage/token-1')).toBe('/api/v1/storage/token-1');
    expect(
      resolveStorageUrl('https://zizi-english-1317557062.cos.ap-guangzhou.myqcloud.com/pending/x'),
    ).toBe('https://zizi-english-1317557062.cos.ap-guangzhou.myqcloud.com/pending/x');
  });

  it('completes bare relative storage urls with the api base path', () => {
    expect(resolveStorageUrl('v1/storage/token-1')).toBe('/api/v1/storage/token-1');
    expect(resolveStorageUrl('./v1/storage/token-1')).toBe('/api/v1/storage/token-1');
  });
});
