import {
  API_BASE,
  CODE_AUTH_EXPIRED,
  setAuthToken,
  setUnauthorizedHandler,
} from './client';
import { UPLOAD_TIMEOUT_MS, uploadForm } from './upload';

interface ProgressEventLike {
  loaded: number;
  total: number;
  lengthComputable: boolean;
}

class MockXhr {
  static latest: MockXhr | null = null;

  upload: { onprogress: ((event: ProgressEventLike) => void) | null } = { onprogress: null };
  onload: (() => void) | null = null;
  onerror: (() => void) | null = null;
  ontimeout: (() => void) | null = null;
  onabort: (() => void) | null = null;
  status = 0;
  responseText = '';
  timeout = 0;
  method = '';
  url = '';
  headers: Record<string, string> = {};
  body: unknown = null;

  constructor() {
    MockXhr.latest = this;
  }

  open(method: string, url: string): void {
    this.method = method;
    this.url = url;
  }

  setRequestHeader(name: string, value: string): void {
    this.headers[name] = value;
  }

  send(body: unknown): void {
    this.body = body;
  }

  respond(status: number, body: unknown): void {
    this.status = status;
    this.responseText = typeof body === 'string' ? body : JSON.stringify(body);
    this.onload?.();
  }
}

class MockFormData {
  readonly entries: { name: string; value: unknown; fileName?: string }[] = [];

  append(name: string, value: unknown, fileName?: string): void {
    this.entries.push({ name, value, fileName });
  }
}

const originalXhr = globalThis.XMLHttpRequest;
const originalFormData = globalThis.FormData;

function uploadSample(onProgress?: (percent: number) => void) {
  return uploadForm<{ id: string }>('/api/v1/admin/lessons/1/audio', {
    fields: { lessonId: '1' },
    files: [
      {
        field: 'audio',
        file: { uri: 'file:///tmp/a.m4a', name: 'a.m4a', type: 'audio/m4a' },
      },
    ],
    onProgress,
  });
}

describe('uploadForm', () => {
  beforeEach(() => {
    MockXhr.latest = null;
    globalThis.XMLHttpRequest = MockXhr as unknown as typeof XMLHttpRequest;
    globalThis.FormData = MockFormData as unknown as typeof FormData;
    setAuthToken(null);
    setUnauthorizedHandler(null);
  });

  afterEach(() => {
    globalThis.XMLHttpRequest = originalXhr;
    globalThis.FormData = originalFormData;
    setAuthToken(null);
    setUnauthorizedHandler(null);
  });

  it('uploads with bearer token and unwraps data', async () => {
    setAuthToken('token-1');
    const promise = uploadSample();
    const xhr = MockXhr.latest!;

    expect(xhr.method).toBe('POST');
    expect(xhr.url).toBe(`${API_BASE}/api/v1/admin/lessons/1/audio`);
    expect(xhr.headers.Authorization).toBe('Bearer token-1');
    expect(xhr.timeout).toBe(UPLOAD_TIMEOUT_MS);
    expect(xhr.body).toBeInstanceOf(MockFormData);
    expect((xhr.body as MockFormData).entries).toEqual([
      { name: 'lessonId', value: '1', fileName: undefined },
      {
        name: 'audio',
        value: { uri: 'file:///tmp/a.m4a', name: 'a.m4a', type: 'audio/m4a' },
        fileName: undefined,
      },
    ]);

    xhr.respond(200, { code: '200', message: 'success', data: { id: '1' } });
    await expect(promise).resolves.toEqual({ id: '1' });
  });

  it('rejects business error with backend code and message', async () => {
    const promise = uploadSample();
    MockXhr.latest!.respond(200, { code: '15009', message: '仅支持 mp3、m4a、wav' });

    await expect(promise).rejects.toMatchObject({
      code: '15009',
      message: '仅支持 mp3、m4a、wav',
    });
  });

  it('notifies unauthorized handler when body code is 302', async () => {
    setAuthToken('token-1');
    const handler = jest.fn();
    setUnauthorizedHandler(handler);
    const promise = uploadSample();

    MockXhr.latest!.respond(200, { code: CODE_AUTH_EXPIRED, message: '登录已过期' });

    await expect(promise).rejects.toMatchObject({ code: CODE_AUTH_EXPIRED });
    expect(handler).toHaveBeenCalledWith(CODE_AUTH_EXPIRED);
  });

  it('notifies unauthorized handler on http 401', async () => {
    setAuthToken('token-1');
    const handler = jest.fn();
    setUnauthorizedHandler(handler);
    const promise = uploadSample();

    MockXhr.latest!.respond(401, { code: '303', message: '未登录' });

    await expect(promise).rejects.toMatchObject({ code: '303', httpStatus: 401 });
    expect(handler).toHaveBeenCalledWith('303');
  });

  it('rejects with network code on request error', async () => {
    const promise = uploadSample();
    MockXhr.latest!.onerror?.();

    await expect(promise).rejects.toMatchObject({ code: '-1' });
  });

  it('reports upload progress as percentage', async () => {
    const onProgress = jest.fn();
    const promise = uploadSample(onProgress);
    const xhr = MockXhr.latest!;

    xhr.upload.onprogress?.({ loaded: 25, total: 100, lengthComputable: true });
    xhr.upload.onprogress?.({ loaded: 100, total: 100, lengthComputable: true });

    expect(onProgress).toHaveBeenNthCalledWith(1, 25);
    expect(onProgress).toHaveBeenNthCalledWith(2, 100);

    xhr.respond(200, { code: '200', data: { id: '1' } });
    await expect(promise).resolves.toEqual({ id: '1' });
  });
});
