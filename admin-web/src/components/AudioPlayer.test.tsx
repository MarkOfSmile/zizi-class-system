import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { useRef } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { fetchAudioLink, type AudioLink } from '../api/lessons';
import { AudioPlayer, type AudioPlayerHandle } from './AudioPlayer';

vi.mock('../api/lessons', async (importOriginal) => {
  const actual = await importOriginal<typeof import('../api/lessons')>();
  return {
    ...actual,
    fetchAudioLink: vi.fn(),
  };
});

const fetchLinkMock = vi.mocked(fetchAudioLink);

function audioLink(url: string, expiresAt: number): AudioLink {
  return {
    audioVersion: 'file-1',
    url,
    expiresAt: String(expiresAt),
    size: '1024',
    contentType: 'audio/mpeg',
    durationMs: 5000,
    fileName: 'demo.mp3',
  };
}

function Harness() {
  const ref = useRef<AudioPlayerHandle>(null);
  return (
    <>
      <button type="button" onClick={() => ref.current?.playAll()}>play-all</button>
      <AudioPlayer ref={ref} lessonId="10" />
    </>
  );
}

async function findAudio(): Promise<HTMLAudioElement> {
  await waitFor(() => expect(document.querySelector('audio')).not.toBeNull());
  return document.querySelector('audio') as HTMLAudioElement;
}

describe('AudioPlayer signed link', () => {
  let playSpy: ReturnType<typeof vi.spyOn>;

  beforeEach(() => {
    fetchLinkMock.mockReset();
    playSpy = vi.spyOn(window.HTMLMediaElement.prototype, 'play').mockResolvedValue(undefined);
    vi.spyOn(window.HTMLMediaElement.prototype, 'load').mockImplementation(() => undefined);
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('plays a fresh signed link without refetching', async () => {
    fetchLinkMock.mockResolvedValue(audioLink('/api/v1/storage/fresh', Date.now() + 3600_000));
    render(<Harness />);
    const audio = await findAudio();

    fireEvent.click(screen.getByRole('button', { name: 'play-all' }));

    await waitFor(() => expect(playSpy).toHaveBeenCalledTimes(1));
    expect(fetchLinkMock).toHaveBeenCalledTimes(1);
    expect(audio.getAttribute('src')).toBe('/api/v1/storage/fresh');
  });

  it('refetches an expired signed link before playing', async () => {
    fetchLinkMock
      .mockResolvedValueOnce(audioLink('/api/v1/storage/expired', Date.now() - 1000))
      .mockResolvedValueOnce(audioLink('/api/v1/storage/fresh', Date.now() + 3600_000));
    render(<Harness />);
    const audio = await findAudio();

    fireEvent.click(screen.getByRole('button', { name: 'play-all' }));

    await waitFor(() => expect(fetchLinkMock).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(audio.getAttribute('src')).toBe('/api/v1/storage/fresh'));
    expect(playSpy).toHaveBeenCalled();
  });

  it('refetches once when playback reports an error, then surfaces the failure', async () => {
    fetchLinkMock
      .mockResolvedValueOnce(audioLink('/api/v1/storage/stale', Date.now() + 3600_000))
      .mockResolvedValueOnce(audioLink('/api/v1/storage/fresh', Date.now() + 3600_000));
    render(<Harness />);
    const audio = await findAudio();

    fireEvent.error(audio);

    await waitFor(() => expect(fetchLinkMock).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(audio.getAttribute('src')).toBe('/api/v1/storage/fresh'));

    fireEvent.error(audio);

    await waitFor(() => expect(screen.getByText('示范音频播放失败')).toBeInTheDocument());
    expect(fetchLinkMock).toHaveBeenCalledTimes(2);
  });
});
