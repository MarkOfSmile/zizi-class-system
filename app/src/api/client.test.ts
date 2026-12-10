import {
  ApiError,
  CODE_AUTH_EXPIRED,
  request,
  setAuthToken,
  setUnauthorizedHandler,
} from './client';

function mockFetch(body: unknown, status = 200): jest.Mock {
  const fetchMock = jest.fn().mockResolvedValue({
    status,
    ok: status >= 200 && status < 300,
    text: async () => JSON.stringify(body),
  });
  globalThis.fetch = fetchMock as unknown as typeof fetch;
  return fetchMock;
}

describe('request', () => {
  beforeEach(() => {
    setAuthToken(null);
    setUnauthorizedHandler(null);
  });

  it('returns data when code is 200', async () => {
    mockFetch({ code: '200', message: 'success', data: { id: '1' } });

    await expect(request<{ id: string }>('/api/v1/demo')).resolves.toEqual({ id: '1' });
  });

  it('throws business error with backend code and message', async () => {
    mockFetch({ code: '12001', message: '笔记不存在或无权访问' });

    await expect(request('/api/v1/notes/1')).rejects.toMatchObject({
      code: '12001',
      message: '笔记不存在或无权访问',
    });
  });

  it('notifies unauthorized handler when token expires', async () => {
    setAuthToken('token');
    const handler = jest.fn();
    setUnauthorizedHandler(handler);
    mockFetch({ code: CODE_AUTH_EXPIRED, message: '登录已过期' });

    await expect(request('/api/v1/notes')).rejects.toBeInstanceOf(ApiError);
    expect(handler).toHaveBeenCalledWith(CODE_AUTH_EXPIRED);
  });

  it('does not clear session for unauthenticated requests', async () => {
    const handler = jest.fn();
    setUnauthorizedHandler(handler);
    mockFetch({ code: '303', message: '未登录' });

    await expect(request('/api/v1/notes')).rejects.toMatchObject({ code: '303' });
    expect(handler).not.toHaveBeenCalled();
  });

  it('throws when http status is not ok', async () => {
    mockFetch({ code: '500', message: '服务异常' }, 500);

    await expect(request('/api/v1/notes')).rejects.toMatchObject({ code: '500' });
  });
});
