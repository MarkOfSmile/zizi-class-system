import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from './client';
import {
  audioLinkExpiresAtMs,
  completeAudioUpload,
  fetchAudioLink,
  requestAudioUpload,
  uploadToPresignedUrl,
} from './lessons';

function jsonResponse(body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status: 200,
    headers: { 'Content-Type': 'application/json' },
  });
}

class MockXMLHttpRequest {
  static instances: MockXMLHttpRequest[] = [];

  method = '';

  url = '';

  status = 0;

  requestHeaders: Record<string, string> = {};

  upload = { onprogress: null as ((event: ProgressEvent) => void) | null };

  onload: (() => void) | null = null;

  onerror: (() => void) | null = null;

  onabort: (() => void) | null = null;

  body: Document | XMLHttpRequestBodyInit | null = null;

  constructor() {
    MockXMLHttpRequest.instances.push(this);
  }

  open(method: string, url: string): void {
    this.method = method;
    this.url = url;
  }

  setRequestHeader(name: string, value: string): void {
    this.requestHeaders[name] = value;
  }

  send(body: Document | XMLHttpRequestBodyInit | null): void {
    this.body = body;
  }
}

function audioFile(): File {
  return new File(['audio-bytes'], 'demo.mp3', { type: 'audio/mpeg' });
}

describe('lessons audio api', () => {
  beforeEach(() => {
    MockXMLHttpRequest.instances = [];
    vi.stubGlobal('XMLHttpRequest', MockXMLHttpRequest);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('requests an upload ticket with file metadata', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({
      code: '200',
      message: 'success',
      data: {
        uploadToken: 'token-1',
        url: '/api/v1/storage/upload-token',
        method: 'PUT',
        expiresAt: '1765520000000',
      },
    }));
    vi.stubGlobal('fetch', fetchMock);

    await expect(requestAudioUpload('10', {
      fileName: 'demo.mp3',
      contentType: 'audio/mpeg',
      size: 1024,
    })).resolves.toMatchObject({ uploadToken: 'token-1', method: 'PUT' });

    const [path, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(path).toBe('/api/v1/web-admin/lessons/10/audio/uploads');
    expect(init.method).toBe('POST');
    expect(JSON.parse(String(init.body))).toEqual({
      fileName: 'demo.mp3',
      contentType: 'audio/mpeg',
      size: 1024,
    });
  });

  it('completes the upload and fetches a same-origin signed link', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({
        code: '200',
        message: 'success',
        data: { id: '10', estimatedCount: 2 },
      }))
      .mockResolvedValueOnce(jsonResponse({
        code: '200',
        message: 'success',
        data: {
          audioVersion: 'file-1',
          url: '/api/v1/storage/audio-token',
          expiresAt: '1765520000000',
          size: '1024',
          contentType: 'audio/mpeg',
          durationMs: 5000,
          fileName: 'demo.mp3',
        },
      }));
    vi.stubGlobal('fetch', fetchMock);

    await expect(completeAudioUpload('10', 'token-1')).resolves.toMatchObject({
      estimatedCount: 2,
    });
    const [completePath, completeInit] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(completePath).toBe('/api/v1/web-admin/lessons/10/audio/complete');
    expect(JSON.parse(String(completeInit.body))).toEqual({ uploadToken: 'token-1' });

    const link = await fetchAudioLink('10');
    expect(fetchMock.mock.calls[1][0]).toBe('/api/v1/web-admin/lessons/10/audio');
    expect(link.url).toBe('/api/v1/storage/audio-token');
    expect(link.audioVersion).toBe('file-1');
    expect(link.size).toBe('1024');
  });

  it('keeps an absolute signed link unchanged', async () => {
    const absolute = 'https://zizi-english-1317557062.cos.ap-guangzhou.myqcloud.com/resource/file-1';
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({
      code: '200',
      message: 'success',
      data: {
        audioVersion: 'file-1',
        url: absolute,
        expiresAt: '1765520000000',
        size: '1024',
        contentType: 'audio/mpeg',
        durationMs: 5000,
        fileName: 'demo.mp3',
      },
    })));

    await expect(fetchAudioLink('10')).resolves.toMatchObject({ url: absolute });
  });

  it('puts the file to the presigned url without a bearer token and reports progress', async () => {
    const file = audioFile();
    const onProgress = vi.fn();
    const promise = uploadToPresignedUrl(
      '/api/v1/storage/upload-token',
      file,
      'audio/mpeg',
      onProgress,
    );
    const xhr = MockXMLHttpRequest.instances[0];

    expect(xhr.method).toBe('PUT');
    expect(xhr.url).toBe('/api/v1/storage/upload-token');
    expect(xhr.requestHeaders).toEqual({ 'Content-Type': 'audio/mpeg' });
    expect(xhr.requestHeaders.Authorization).toBeUndefined();
    expect(xhr.body).toBe(file);

    xhr.upload.onprogress?.({
      lengthComputable: true,
      loaded: 512,
      total: 1024,
    } as ProgressEvent);
    expect(onProgress).toHaveBeenCalledWith(50);

    xhr.status = 200;
    xhr.onload?.();
    await expect(promise).resolves.toBeUndefined();
    expect(onProgress).toHaveBeenCalledWith(100);
  });

  it('uses an absolute presigned url unchanged', async () => {
    const absolute = 'https://zizi-english-1317557062.cos.ap-guangzhou.myqcloud.com/pending/file-1';
    const promise = uploadToPresignedUrl(absolute, audioFile(), 'audio/mpeg');
    const xhr = MockXMLHttpRequest.instances[0];

    expect(xhr.url).toBe(absolute);
    xhr.status = 204;
    xhr.onload?.();
    await expect(promise).resolves.toBeUndefined();
  });

  it('completes a bare relative presigned url with the api base path', async () => {
    const promise = uploadToPresignedUrl('v1/storage/upload-token', audioFile(), 'audio/wav');
    const xhr = MockXMLHttpRequest.instances[0];

    expect(xhr.url).toBe('/api/v1/storage/upload-token');
    xhr.status = 200;
    xhr.onload?.();
    await expect(promise).resolves.toBeUndefined();
  });

  it('rejects non-2xx responses with a readable error', async () => {
    const promise = uploadToPresignedUrl('/api/v1/storage/upload-token', audioFile(), 'audio/mpeg');
    const xhr = MockXMLHttpRequest.instances[0];

    xhr.status = 403;
    xhr.onload?.();

    await expect(promise).rejects.toMatchObject({
      code: '403',
      message: '上传失败（403）',
    });
  });

  it('rejects network failures with an ApiError', async () => {
    const promise = uploadToPresignedUrl('/api/v1/storage/upload-token', audioFile(), 'audio/mpeg');
    MockXMLHttpRequest.instances[0].onerror?.();

    await expect(promise).rejects.toBeInstanceOf(ApiError);
  });

  it('parses epoch and ISO expiry values', () => {
    expect(audioLinkExpiresAtMs('1765520000000')).toBe(1765520000000);
    expect(audioLinkExpiresAtMs(1765520000000)).toBe(1765520000000);
    expect(audioLinkExpiresAtMs('2026-12-12T10:00:00Z')).toBe(Date.parse('2026-12-12T10:00:00Z'));
    expect(audioLinkExpiresAtMs(null)).toBe(0);
    expect(audioLinkExpiresAtMs('')).toBe(0);
    expect(audioLinkExpiresAtMs('not-a-date')).toBe(0);
  });
});
