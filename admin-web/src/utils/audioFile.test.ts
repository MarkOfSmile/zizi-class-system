import { describe, expect, it } from 'vitest';
import {
  MAX_AUDIO_BYTES,
  audioExtension,
  audioMimeType,
  isSupportedAudioFile,
} from './audioFile';

describe('audioFile', () => {
  it('extracts lowercase extension', () => {
    expect(audioExtension('Lesson.MP3')).toBe('mp3');
    expect(audioExtension('no-extension')).toBe('');
  });

  it('accepts mp3/m4a/wav and rejects others', () => {
    expect(isSupportedAudioFile('a.mp3')).toBe(true);
    expect(isSupportedAudioFile('a.m4a')).toBe(true);
    expect(isSupportedAudioFile('a.wav', 1024)).toBe(true);
    expect(isSupportedAudioFile('a.pdf')).toBe(false);
    expect(isSupportedAudioFile('a.mp3', MAX_AUDIO_BYTES + 1)).toBe(false);
  });

  it('maps mime types', () => {
    expect(audioMimeType('a.mp3')).toBe('audio/mpeg');
    expect(audioMimeType('a.m4a')).toBe('audio/mp4');
    expect(audioMimeType('a.wav')).toBe('audio/wav');
    expect(audioMimeType('a.txt')).toBe('application/octet-stream');
  });
});
