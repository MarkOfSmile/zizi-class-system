import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { message } from 'antd';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../../api/client';
import {
  completeAudioUpload,
  fetchAudioLink,
  getLesson,
  requestAudioUpload,
  saveLessonTimings,
  uploadToPresignedUrl,
} from '../../api/lessons';
import type { AdminLesson, AdminLessonAudio } from '../../api/types';
import { AUDIO_FORMAT_MESSAGE } from '../../utils/audioFile';
import { LessonAudioPage } from './LessonAudioPage';

vi.mock('../../api/lessons', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../../api/lessons')>();
  return {
    ...actual,
    getLesson: vi.fn(),
    saveLessonTimings: vi.fn(),
    requestAudioUpload: vi.fn(),
    completeAudioUpload: vi.fn(),
    fetchAudioLink: vi.fn(),
    uploadToPresignedUrl: vi.fn(),
  };
});

const getLessonMock = vi.mocked(getLesson);
const saveTimingsMock = vi.mocked(saveLessonTimings);
const requestUploadMock = vi.mocked(requestAudioUpload);
const completeUploadMock = vi.mocked(completeAudioUpload);
const uploadMock = vi.mocked(uploadToPresignedUrl);
const fetchLinkMock = vi.mocked(fetchAudioLink);

const baseLesson: AdminLesson = {
  id: '10',
  textbookId: '1',
  textbookName: '三年级上册',
  unitName: 'Unit 1',
  title: 'Hello',
  sentenceCount: 2,
  audioReady: false,
  audioDurationMs: null,
  sentences: [
    { id: 's1', seq: 1, text: 'Hello.', startMs: null, endMs: null },
    { id: 's2', seq: 2, text: 'Hi.', startMs: null, endMs: null },
  ],
  audioFileName: null,
  audioSize: null,
  audioContentType: null,
  audioUploadedAt: null,
};

const uploadedLesson: AdminLessonAudio = {
  ...baseLesson,
  audioReady: true,
  audioDurationMs: 5000,
  audioFileName: 'demo.mp3',
  audioSize: '11',
  audioContentType: 'audio/mpeg',
  audioUploadedAt: '2026-12-12T10:00:00',
  estimatedCount: 0,
  sentences: [
    { id: 's1', seq: 1, text: 'Hello.', startMs: 0, endMs: 2000 },
    { id: 's2', seq: 2, text: 'Hi.', startMs: 2000, endMs: 5000 },
  ],
};

const uploadTicket = {
  uploadToken: 'token-1',
  url: '/api/v1/storage/upload-token',
  method: 'PUT',
  expiresAt: String(Date.now() + 15 * 60 * 1000),
};

function noopMessage(): ReturnType<typeof message.success> {
  return (() => undefined) as unknown as ReturnType<typeof message.success>;
}

const successSpy = vi.spyOn(message, 'success');
const errorSpy = vi.spyOn(message, 'error');

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/lessons/10/audio']}>
      <Routes>
        <Route path="/lessons/:id/audio" element={<LessonAudioPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

async function chooseAudio(file: File) {
  await screen.findByText(/示范音频 · Hello/);
  const input = document.querySelector('input[type="file"]');
  expect(input).not.toBeNull();
  fireEvent.change(input as HTMLInputElement, { target: { files: [file] } });
}

describe('LessonAudioPage upload flow', () => {
  beforeEach(() => {
    successSpy.mockReset().mockReturnValue(noopMessage());
    errorSpy.mockReset().mockReturnValue(noopMessage());
    getLessonMock.mockReset().mockResolvedValue(baseLesson);
    saveTimingsMock.mockReset();
    requestUploadMock.mockReset();
    completeUploadMock.mockReset();
    uploadMock.mockReset();
    fetchLinkMock.mockReset().mockResolvedValue({
      audioVersion: 'file-2',
      url: '/api/v1/storage/audio-token',
      expiresAt: String(Date.now() + 60 * 60 * 1000),
      size: '11',
      contentType: 'audio/mpeg',
      durationMs: 5000,
      fileName: 'demo.mp3',
    });
  });

  afterEach(() => {
    successSpy.mockClear();
    errorSpy.mockClear();
  });

  it('runs request, direct upload and complete in order with progress', async () => {
    requestUploadMock.mockResolvedValue(uploadTicket);
    let finishUpload: (() => void) | undefined;
    uploadMock.mockImplementation((_url, _file, _contentType, onProgress) => {
      onProgress?.(37);
      return new Promise<void>((resolve) => {
        finishUpload = resolve;
      });
    });
    completeUploadMock.mockResolvedValue(uploadedLesson);

    const file = new File(['audio-bytes'], 'demo.mp3', { type: 'audio/mpeg' });
    renderPage();
    await chooseAudio(file);

    expect(await screen.findByText('37%')).toBeInTheDocument();
    expect(requestUploadMock).toHaveBeenCalledWith('10', {
      fileName: 'demo.mp3',
      contentType: 'audio/mpeg',
      size: file.size,
    });

    await act(async () => {
      finishUpload?.();
    });
    await waitFor(() => expect(completeUploadMock).toHaveBeenCalledWith('10', 'token-1'));

    expect(uploadMock).toHaveBeenCalledWith(
      uploadTicket.url,
      file,
      'audio/mpeg',
      expect.any(Function),
    );
    const requestOrder = requestUploadMock.mock.invocationCallOrder[0];
    const uploadOrder = uploadMock.mock.invocationCallOrder[0];
    const completeOrder = completeUploadMock.mock.invocationCallOrder[0];
    expect(requestOrder).toBeLessThan(uploadOrder);
    expect(uploadOrder).toBeLessThan(completeOrder);
    expect(successSpy).toHaveBeenCalledWith('已自动定位 2 句');
    expect(await screen.findByText('demo.mp3')).toBeInTheDocument();
  });

  it('shows the estimated sentence hint when complete reports estimates', async () => {
    requestUploadMock.mockResolvedValue(uploadTicket);
    uploadMock.mockResolvedValue(undefined);
    completeUploadMock.mockResolvedValue({ ...uploadedLesson, estimatedCount: 1 });

    renderPage();
    await chooseAudio(new File(['audio-bytes'], 'demo.mp3', { type: 'audio/mpeg' }));

    await waitFor(() => expect(successSpy).toHaveBeenCalledWith(
      '已自动定位 2 句，其中 1 句按字数估算',
    ));
  });

  it('reports direct upload failure and does not complete', async () => {
    requestUploadMock.mockResolvedValue(uploadTicket);
    uploadMock.mockRejectedValue(new ApiError('403', '上传失败（403）'));

    renderPage();
    await chooseAudio(new File(['audio-bytes'], 'demo.mp3', { type: 'audio/mpeg' }));

    await waitFor(() => expect(errorSpy).toHaveBeenCalledWith('音频直传失败：上传失败（403）'));
    expect(completeUploadMock).not.toHaveBeenCalled();
    expect(successSpy).not.toHaveBeenCalled();
  });

  it('reports registration failure and asks for a re-upload', async () => {
    requestUploadMock.mockResolvedValue(uploadTicket);
    uploadMock.mockResolvedValue(undefined);
    completeUploadMock.mockRejectedValue(new ApiError('13004', '上传登记凭证无效或已过期'));

    renderPage();
    await chooseAudio(new File(['audio-bytes'], 'demo.mp3', { type: 'audio/mpeg' }));

    await waitFor(() => expect(errorSpy).toHaveBeenCalled());
    const text = String(errorSpy.mock.calls[0][0]);
    expect(text).toContain('登记失败');
    expect(text).toContain('请重新上传音频');
    expect(successSpy).not.toHaveBeenCalled();
  });

  it('rejects unsupported files before requesting an upload', async () => {
    renderPage();
    await chooseAudio(new File(['text'], 'notes.txt', { type: 'text/plain' }));

    await waitFor(() => expect(errorSpy).toHaveBeenCalledWith(AUDIO_FORMAT_MESSAGE));
    expect(requestUploadMock).not.toHaveBeenCalled();
  });
});
