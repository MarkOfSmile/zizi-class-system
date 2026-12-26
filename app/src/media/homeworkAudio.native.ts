/**
 * 作业整篇音频播放：先按音频版本取本地缓存文件（未命中时下载并显示进度），
 * 再用 expo-audio 播放/暂停，不提供拖动进度。
 */
import { setAudioModeAsync, useAudioPlayer, useAudioPlayerStatus } from 'expo-audio';
import { useCallback, useEffect, useRef, useState } from 'react';
import { resolveStorageUrl } from '../api/storage';
import { findCachedAudio, getOrDownloadAudio } from '../offline/audioCache';

export interface AudioPlaybackLink {
  url: string;
  /** 后端 Long 序列化为字符串；兼容数字 */
  size?: number | string | null;
  contentType?: string | null;
  fileName?: string | null;
}

export interface HomeworkAudioSource {
  /** 音频版本；为空时直接播放签名直链，不进本地缓存 */
  audioVersion?: string | null;
  /** 申请签名直链；缓存命中时不会调用 */
  loadLink: () => Promise<AudioPlaybackLink>;
}

export interface HomeworkAudioController {
  playing: boolean;
  positionMs: number;
  durationMs: number;
  play: () => void;
  playFrom: (positionMs: number) => void;
  pause: () => void;
  stop: () => void;
  error: string | null;
  /** 本地音频是否已准备好 */
  ready: boolean;
  downloading: boolean;
  downloadPercent: number;
  retry: () => void;
}

export function useHomeworkAudio(source: HomeworkAudioSource | null): HomeworkAudioController {
  const sourceKey = source ? (source.audioVersion ?? 'direct') : null;
  const sourceRef = useRef<HomeworkAudioSource | null>(source);
  const [localUri, setLocalUri] = useState<string | null>(null);
  const [downloading, setDownloading] = useState(false);
  const [downloadPercent, setDownloadPercent] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [attempt, setAttempt] = useState(0);
  const player = useAudioPlayer(localUri ? { uri: localUri } : null, { updateInterval: 250 });
  const status = useAudioPlayerStatus(player);
  const mountedRef = useRef(true);

  // iOS 上 expo-audio 默认是 ambient 类别，会被静音键压掉；课文音频在静音下也必须出声。
  useEffect(() => {
    void setAudioModeAsync({ playsInSilentMode: true }).catch(() => undefined);
  }, []);

  useEffect(() => {
    sourceRef.current = source;
  }, [source]);

  useEffect(() => {
    let cancelled = false;
    setLocalUri(null);
    setError(null);
    setDownloadPercent(0);
    setDownloading(false);
    const currentSource = sourceRef.current;
    if (!currentSource) {
      return;
    }
    const version = currentSource.audioVersion ?? null;
    const loadLink = currentSource.loadLink;
    const prepare = async () => {
      if (version) {
        // 先查缓存，命中时不展示下载进度，也不会额外申请直链。
        const local = await findCachedAudio(version);
        if (cancelled) {
          return;
        }
        if (local) {
          setLocalUri(local.uri);
          setDownloadPercent(100);
          return;
        }
        setDownloading(true);
        const downloaded = await getOrDownloadAudio(version, loadLink, (percent) => {
          if (!cancelled) {
            setDownloadPercent(percent);
          }
        });
        if (cancelled) {
          return;
        }
        setLocalUri(downloaded.uri);
        return;
      }
      setDownloading(true);
      const link = await loadLink();
      if (cancelled) {
        return;
      }
      setLocalUri(resolveStorageUrl(link.url));
    };
    void prepare()
      .then(() => {
        if (!cancelled) {
          setDownloading(false);
          setDownloadPercent(100);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setDownloading(false);
          setError('音频下载失败，请重试');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [attempt, sourceKey]);

  const retry = useCallback(() => {
    setError(null);
    setAttempt((current) => current + 1);
  }, []);

  const play = useCallback(() => {
    if (!sourceRef.current) {
      setError('音频加载失败，请重试');
      return;
    }
    if (!localUri) {
      setError(downloading ? '音频下载中，请稍候' : '音频下载失败，请重试');
      return;
    }
    setError(null);
    try {
      player.play();
    } catch {
      setError('播放失败，请重试');
    }
  }, [downloading, localUri, player]);

  const playFrom = useCallback((positionMs: number) => {
    if (!sourceRef.current) {
      setError('音频加载失败，请重试');
      return;
    }
    if (!localUri) {
      setError(downloading ? '音频下载中，请稍候' : '音频下载失败，请重试');
      return;
    }
    setError(null);
    const seconds = Math.max(0, positionMs) / 1000;
    player.seekTo(seconds)
      .then(() => player.play())
      .catch(() => setError('播放失败，请重试'));
  }, [downloading, localUri, player]);

  const pause = useCallback(() => {
    try {
      player.pause();
    } catch {
      // 暂停失败不阻断页面
    }
  }, [player]);

  const stop = useCallback(() => {
    try {
      player.pause();
      player.seekTo(0).catch(() => undefined);
    } catch {
      // 停止失败不阻断页面
    }
  }, [player]);

  useEffect(() => () => {
    mountedRef.current = false;
    try {
      player.pause();
    } catch {
      // 卸载时忽略播放器错误
    }
  }, [player]);

  const playbackError = status.error ? '播放失败，请重试' : null;

  return {
    playing: status.playing,
    positionMs: Math.round((status.currentTime ?? 0) * 1000),
    durationMs: Math.round((status.duration ?? 0) * 1000),
    play,
    playFrom,
    pause,
    stop,
    error: error ?? playbackError,
    ready: localUri !== null,
    downloading,
    downloadPercent,
    retry,
  };
}
