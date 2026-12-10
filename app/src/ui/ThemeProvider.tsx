/**
 * 主题 Provider：跟随系统 / 深色 / 浅色三选一，选择持久化到 SecureStore，启动时恢复。
 */
import * as SecureStore from 'expo-secure-store';
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useColorScheme } from 'react-native';
import {
  darkTheme,
  lightTheme,
  resolveThemeName,
  ThemeContext,
  type ThemeMode,
} from './theme';

/** 本地持久化的主题模式键。 */
export const THEME_MODE_STORAGE_KEY = 'classbuddy.theme.mode';

function parseMode(raw: string | null | undefined): ThemeMode | null {
  return raw === 'system' || raw === 'light' || raw === 'dark' ? raw : null;
}

export function ThemeProvider({ children }: { children: React.ReactNode }) {
  const systemScheme = useColorScheme();
  const [mode, setModeState] = useState<ThemeMode>('system');

  // 启动恢复：读取失败或值非法时保持「跟随系统」。
  useEffect(() => {
    let mounted = true;
    SecureStore.getItemAsync(THEME_MODE_STORAGE_KEY)
      .then((raw) => {
        const stored = parseMode(raw);
        if (mounted && stored) {
          setModeState(stored);
        }
      })
      .catch(() => undefined);
    return () => {
      mounted = false;
    };
  }, []);

  const setMode = useCallback((next: ThemeMode) => {
    // 立即生效，再异步落盘；落盘失败不影响本次使用。
    setModeState(next);
    SecureStore.setItemAsync(THEME_MODE_STORAGE_KEY, next).catch(() => undefined);
  }, []);

  const themeName = resolveThemeName(mode, systemScheme);
  const value = useMemo(() => {
    const tokens = themeName === 'dark' ? darkTheme : lightTheme;
    return {
      mode,
      themeName,
      isDark: themeName === 'dark',
      tokens,
      setMode,
    };
  }, [mode, setMode, themeName]);

  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>;
}
