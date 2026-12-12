/**
 * 管理端示范音频上传：三步流程（申请、直传、登记）的调用顺序与参数。
 */
jest.mock('./client', () => ({
  request: jest.fn(),
}));

jest.mock('./storage', () => ({
  putToPresignedUrl: jest.fn(),
  resolveLocalFileSize: jest.fn(),
}));

import { request } from './client';
import { putToPresignedUrl, resolveLocalFileSize } from './storage';
import { adminApi } from './admin';

const mockedRequest = request as jest.MockedFunction<typeof request>;
const mockedPut = putToPresignedUrl as jest.MockedFunction<typeof putToPresignedUrl>;
const mockedSize = resolveLocalFileSize as jest.MockedFunction<typeof resolveLocalFileSize>;

describe('adminApi.uploadAudio', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedPut.mockResolvedValue(undefined);
  });

  it('按申请、直传、登记的顺序执行并回传进度', async () => {
    mockedRequest
      .mockResolvedValueOnce({
        uploadToken: 'token-1',
        url: '/api/v1/storage/upload-token',
        method: 'PUT',
        expiresAt: '1',
      })
      .mockResolvedValueOnce({ id: 'lesson-1', estimatedCount: 3 });
    const progress = jest.fn();

    const result = await adminApi.uploadAudio(
      'lesson-1',
      { uri: 'file:///a.wav', name: 'a.wav', mimeType: 'audio/wav', size: 288044 },
      progress,
    );

    expect(mockedRequest.mock.calls[0][0]).toBe('/api/v1/admin/lessons/lesson-1/audio/uploads');
    expect(mockedRequest.mock.calls[0][1]).toMatchObject({
      method: 'POST',
      body: { fileName: 'a.wav', contentType: 'audio/wav', size: 288044 },
    });
    expect(mockedPut).toHaveBeenCalledWith(
      '/api/v1/storage/upload-token',
      'file:///a.wav',
      'audio/wav',
      progress,
    );
    expect(mockedRequest.mock.calls[1][0]).toBe('/api/v1/admin/lessons/lesson-1/audio/complete');
    expect(mockedRequest.mock.calls[1][1]).toMatchObject({
      method: 'POST',
      body: { uploadToken: 'token-1' },
      timeoutMs: 120_000,
    });
    expect(result).toEqual({ id: 'lesson-1', estimatedCount: 3 });
    expect(mockedSize).not.toHaveBeenCalled();
  });

  it('文件大小未知时先读取本地文件大小再申请', async () => {
    mockedSize.mockResolvedValue(1024);
    mockedRequest
      .mockResolvedValueOnce({
        uploadToken: 'token-2',
        url: 'https://cos.example/pending/file',
        method: 'PUT',
        expiresAt: '1',
      })
      .mockResolvedValueOnce({ id: 'lesson-2', estimatedCount: 1 });

    await adminApi.uploadAudio('lesson-2', {
      uri: 'file:///b.m4a',
      name: 'b.m4a',
      mimeType: 'audio/m4a',
    });

    expect(mockedSize).toHaveBeenCalledWith('file:///b.m4a');
    expect(mockedRequest.mock.calls[0][1]).toMatchObject({
      body: { fileName: 'b.m4a', contentType: 'audio/m4a', size: 1024 },
    });
  });

  it('直传失败时不再登记', async () => {
    mockedRequest.mockResolvedValueOnce({
      uploadToken: 'token-3',
      url: '/api/v1/storage/upload-token',
      method: 'PUT',
      expiresAt: '1',
    });
    mockedPut.mockRejectedValueOnce(new Error('网络失败'));

    await expect(
      adminApi.uploadAudio('lesson-3', {
        uri: 'file:///c.wav',
        name: 'c.wav',
        mimeType: 'audio/wav',
        size: 10,
      }),
    ).rejects.toThrow('网络失败');
    expect(mockedRequest).toHaveBeenCalledTimes(1);
  });
});
