/**
 * 会话上下文：登录态持久化与全局登录失效处理。
 */
import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/auth';
import { getAuthToken, setAuthToken, setUnauthorizedHandler } from '../api/client';
import type { LoginResult, User } from '../api/types';
import {
  clearStoredSession,
  readStoredSessionCandidates,
  writeStoredSession,
} from './sessionStorage';

export interface SessionState {
  token: string;
  expiresAt: number | null;
  profile: User;
}

export type AuthEvent = 'expired';

interface SessionContextValue {
  loading: boolean;
  session: SessionState | null;
  authEvent: AuthEvent | null;
  consumeAuthEvent: () => void;
  signIn: (result: LoginResult) => Promise<void>;
  signOut: () => Promise<void>;
  refreshProfile: () => Promise<User>;
  updateProfile: (profile: User) => void;
}

const SessionContext = createContext<SessionContextValue | null>(null);

/** 解析单个持久化副本；结构不完整视为无效。 */
function parseStoredSession(raw: string): SessionState | null {
  try {
    const parsed = JSON.parse(raw) as Partial<SessionState>;
    if (typeof parsed.token !== 'string' || !parsed.token) {
      return null;
    }
    if (!parsed.profile || typeof parsed.profile !== 'object' || !parsed.profile.id) {
      return null;
    }
    return {
      token: parsed.token,
      expiresAt: typeof parsed.expiresAt === 'number' ? parsed.expiresAt : null,
      profile: parsed.profile,
    };
  } catch {
    return null;
  }
}

/** 从多个副本中选择过期时间最晚的有效登录态。 */
function latestValidSession(candidates: string[]): SessionState | null {
  let best: SessionState | null = null;
  const now = Date.now();
  for (const raw of candidates) {
    const session = parseStoredSession(raw);
    if (!session || (session.expiresAt !== null && session.expiresAt <= now)) {
      continue;
    }
    if (!best || (session.expiresAt ?? Number.POSITIVE_INFINITY)
      > (best.expiresAt ?? Number.POSITIVE_INFINITY)) {
      best = session;
    }
  }
  return best;
}

function persistSession(session: SessionState): void {
  writeStoredSession(JSON.stringify(session)).catch(() => undefined);
}

export function SessionProvider({ children }: { children: React.ReactNode }) {
  const [loading, setLoading] = useState(true);
  const [session, setSession] = useState<SessionState | null>(null);
  const [authEvent, setAuthEvent] = useState<AuthEvent | null>(null);

  useEffect(() => {
    let mounted = true;
    readStoredSessionCandidates()
      .then((candidates) => {
        if (!mounted) {
          return;
        }
        const restored = latestValidSession(candidates.map((item) => item.raw));
        if (!restored) {
          if (candidates.length > 0) {
            clearStoredSession().catch(() => undefined);
          }
          return;
        }
        setAuthToken(restored.token);
        setSession(restored);
      })
      .catch(() => undefined)
      .finally(() => {
        if (mounted) {
          setLoading(false);
        }
      });
    return () => {
      mounted = false;
    };
  }, []);

  const clearSession = useCallback(async () => {
    setAuthToken(null);
    setSession(null);
    await clearStoredSession();
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setAuthEvent('expired');
      clearSession().catch(() => undefined);
    });
    return () => setUnauthorizedHandler(null);
  }, [clearSession]);

  const signIn = useCallback(async (result: LoginResult) => {
    const expiresInSeconds = Number(result.expiresIn);
    const next: SessionState = {
      token: result.token,
      expiresAt: Number.isFinite(expiresInSeconds) && expiresInSeconds > 0
        ? Date.now() + expiresInSeconds * 1000
        : null,
      profile: result.user,
    };
    setAuthToken(next.token);
    try {
      await writeStoredSession(JSON.stringify(next));
    } catch (error) {
      setAuthToken(null);
      throw error;
    }
    setSession(next);
    setAuthEvent(null);
    try {
      const profile = await authApi.profile();
      const merged = { ...next, profile: { ...next.profile, ...profile } };
      setSession(merged);
      persistSession(merged);
    } catch {
      // 资料加载失败不阻断登录，页面按登录返回的资料兜底展示。
    }
  }, []);

  const signOut = useCallback(async () => {
    await clearSession();
  }, [clearSession]);

  const refreshProfile = useCallback(async () => {
    if (!getAuthToken()) {
      throw new Error('登录态尚未就绪');
    }
    const profile = await authApi.profile();
    setSession((current) => {
      if (!current) {
        return current;
      }
      const merged = { ...current, profile: { ...current.profile, ...profile } };
      persistSession(merged);
      return merged;
    });
    return profile;
  }, []);

  const updateProfile = useCallback((profile: User) => {
    setSession((current) => {
      if (!current) {
        return current;
      }
      const merged = { ...current, profile: { ...current.profile, ...profile } };
      persistSession(merged);
      return merged;
    });
  }, []);

  const value = useMemo<SessionContextValue>(
    () => ({
      loading,
      session,
      authEvent,
      consumeAuthEvent: () => setAuthEvent(null),
      signIn,
      signOut,
      refreshProfile,
      updateProfile,
    }),
    [loading, session, authEvent, signIn, signOut, refreshProfile, updateProfile],
  );

  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession(): SessionContextValue {
  const context = useContext(SessionContext);
  if (!context) {
    throw new Error('useSession 必须在 SessionProvider 内使用');
  }
  return context;
}
