import { beforeEach, describe, expect, it } from 'vitest';
import {
  SESSION_STORAGE_KEY,
  clearSession,
  loadSession,
  saveSession,
} from './session';

describe('admin session', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it('saves and loads a session', () => {
    const session = saveSession({ token: 'token-1', expiresIn: 3600, username: 'admin' });

    expect(session.expiresAt).toBeGreaterThan(Date.now());
    expect(loadSession()).toEqual(session);
    expect(window.localStorage.getItem(SESSION_STORAGE_KEY)).toContain('token-1');
  });

  it('clears an expired session', () => {
    window.localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify({
      token: 'expired',
      expiresAt: Date.now() - 1,
      username: 'admin',
    }));

    expect(loadSession()).toBeNull();
    expect(window.localStorage.getItem(SESSION_STORAGE_KEY)).toBeNull();
  });

  it('clears invalid json without throwing', () => {
    window.localStorage.setItem(SESSION_STORAGE_KEY, '{not-json');

    expect(loadSession()).toBeNull();
  });

  it('clears session on logout', () => {
    saveSession({ token: 'token-1', expiresIn: 3600, username: 'admin' });
    clearSession();

    expect(loadSession()).toBeNull();
  });
});
