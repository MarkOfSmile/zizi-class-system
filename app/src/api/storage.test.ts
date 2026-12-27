import { Platform } from 'react-native';
import { API_BASE } from './client';
import {
  PHOTO_JPEG_QUALITY,
  PHOTO_MAX_EDGE,
  compressImageForUpload,
  putToPresignedUrl,
  resolveStorageUrl,
} from './storage';

jest.mock('expo-file-system', () => {
  class MockFile {
    readonly uri: string;

    constructor(uri: string) {
      this.uri = uri;
    }

    get exists(): boolean {
      return true;
    }

    get size(): number {
      return 1234;
    }

    delete(): void {}
  }
  return { File: MockFile };
});

jest.mock('expo-image-manipulator', () => {
  const saveAsync = jest.fn(async () => ({
    uri: 'file:///cache/compressed.jpg',
    width: 1600,
    height: 1200,
  }));
  const release = jest.fn();
  const renderAsync = jest.fn(async () => ({ saveAsync, release }));
  const manipulate = jest.fn(() => ({ renderAsync, release }));
  return {
    SaveFormat: { JPEG: 'jpeg' },
    ImageManipulator: { manipulate },
    __mock: { manipulate, renderAsync, saveAsync, release },
  };
});

interface ManipulatorMock {
  manipulate: jest.Mock;
  renderAsync: jest.Mock;
  saveAsync: jest.Mock;
}

const manipulatorMock = (
  jest.requireMock('expo-image-manipulator') as { __mock: ManipulatorMock }
).__mock;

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

  respond(status: number, payload: unknown): void {
    this.status = status;
    this.responseText = typeof payload === 'string' ? payload : JSON.stringify(payload);
    this.onload?.();
  }
}

const originalXhr = globalThis.XMLHttpRequest;

describe('resolveStorageUrl', () => {
  it('相对直链按 API_BASE 补全，绝对地址原样返回', () => {
    expect(resolveStorageUrl('/api/v1/storage/token')).toBe(`${API_BASE}/api/v1/storage/token`);
    expect(resolveStorageUrl('https://cos.example.com/a.mp3?sign=1'))
      .toBe('https://cos.example.com/a.mp3?sign=1');
  });
});

describe('compressImageForUpload', () => {
  beforeEach(() => {
    manipulatorMock.manipulate.mockClear();
    manipulatorMock.renderAsync.mockClear();
    manipulatorMock.saveAsync.mockClear();
  });

  it('长边限制 1600、JPEG 质量 0.8 并返回字节数', async () => {
    const prepared = await compressImageForUpload({
      uri: 'file:///tmp/p.png',
      name: 'p.png',
      mimeType: 'image/png',
    });

    expect(manipulatorMock.manipulate).toHaveBeenCalledWith('file:///tmp/p.png', {
      maxWidth: PHOTO_MAX_EDGE,
      maxHeight: PHOTO_MAX_EDGE,
    });
    expect(manipulatorMock.saveAsync).toHaveBeenCalledWith({
      compress: PHOTO_JPEG_QUALITY,
      format: 'jpeg',
    });
    expect(prepared).toEqual({
      uri: 'file:///cache/compressed.jpg',
      name: 'p.jpg',
      mimeType: 'image/jpeg',
      size: 1234,
    });
  });
});

describe('putToPresignedUrl', () => {
  beforeEach(() => {
    MockXhr.latest = null;
    globalThis.XMLHttpRequest = MockXhr as unknown as typeof XMLHttpRequest;
  });

  afterEach(() => {
    globalThis.XMLHttpRequest = originalXhr;
  });

  it('PUT 到补全后的直链，不带 Bearer，并上报进度', async () => {
    const onProgress = jest.fn();
    const promise = putToPresignedUrl(
      '/api/v1/storage/upload-token',
      'file:///tmp/a.jpg',
      'image/jpeg',
      onProgress,
    );
    const xhr = MockXhr.latest;
    expect(xhr).not.toBeNull();
    if (!xhr) {
      return;
    }
    expect(xhr.method).toBe('PUT');
    expect(xhr.url).toBe(`${API_BASE}/api/v1/storage/upload-token`);
    expect(xhr.headers['Content-Type']).toBe('image/jpeg');
    expect(xhr.headers.Authorization).toBeUndefined();
    if (Platform.OS !== 'web') {
      expect(xhr.body).toEqual({
        uri: 'file:///tmp/a.jpg',
        type: 'image/jpeg',
        name: 'a.jpg',
      });
    }

    xhr.upload.onprogress?.({ loaded: 25, total: 100, lengthComputable: true });
    xhr.upload.onprogress?.({ loaded: 100, total: 100, lengthComputable: true });
    expect(onProgress).toHaveBeenNthCalledWith(1, 25);
    expect(onProgress).toHaveBeenNthCalledWith(2, 100);

    xhr.respond(200, '');
    await expect(promise).resolves.toBeUndefined();
  });

  it('非 2xx 抛带后端错误码的 ApiError', async () => {
    const promise = putToPresignedUrl('https://cos.example.com/a.jpg', 'file:///tmp/a.jpg', 'image/jpeg');
    MockXhr.latest?.respond(403, { code: '13006', message: '存储直链无效或已过期' });

    await expect(promise).rejects.toMatchObject({
      code: '13006',
      message: '存储直链无效或已过期',
      httpStatus: 403,
    });
  });

  it('网络失败抛 -1', async () => {
    const promise = putToPresignedUrl('https://cos.example.com/a.jpg', 'file:///tmp/a.jpg', 'image/jpeg');
    MockXhr.latest?.onerror?.();

    await expect(promise).rejects.toMatchObject({ code: '-1' });
  });
});
