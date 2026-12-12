/**
 * 明暗两套语义 Token（zizi英语默认主题：暖白基座 + 柿子橙强调色）。
 *
 * <p>新代码统一使用 `useTheme()` 取当前主题的 tokens 与 setMode；下方导出的
 * `colors` / `radius` / `spacing` 仅为存量代码过渡兼容，新代码不再引用。
 */
import { createContext, useContext } from 'react';
import { Platform } from 'react-native';

/** 用户选择：跟随系统 / 固定浅色 / 固定深色。 */
export type ThemeMode = 'system' | 'light' | 'dark';

/** 实际生效的主题名。 */
export type ThemeName = 'light' | 'dark';

export interface ThemeColors {
  /** 页面底色 */
  bg: string;
  /** 卡片/面板 */
  surface: string;
  /** 输入框、次级面板 */
  surface2: string;
  /** 更深的填充（图标底、分段控件） */
  surface3: string;
  /** 发丝分割线 */
  line: string;
  /** 强分割线/描边 */
  lineStrong: string;
  /** 主文字 */
  fg: string;
  /** 次文字 */
  fg2: string;
  /** 辅助文字 */
  fg3: string;
  /** 强调色（柿子橙） */
  accent: string;
  /** 强调色上的文字 */
  onAccent: string;
  /** 成功/已通过 */
  success: string;
  successSoft: string;
  /** 待审核/进行中 */
  pending: string;
  pendingSoft: string;
  /** 危险/驳回/冻结 */
  danger: string;
  dangerSoft: string;
  /** 遮罩 */
  scrim: string;
}

export interface ThemeRadius {
  /** 大卡片（项目名片、统计） */
  card: number;
  /** 普通卡片/列表项 */
  item: number;
  /** 缩略图/输入框 */
  thumb: number;
  /** 胶囊按钮/标签 */
  pill: number;
  /** 弹窗 */
  dialog: number;
}

export interface ThemeSpacing {
  /** 页面左右留白 */
  page: number;
  /** 常规间距 */
  gap: number;
  /** 12px 间距 */
  gap12: number;
}

export interface ThemeFonts {
  body?: string;
  num?: string;
}

export interface ThemeTokens {
  colors: ThemeColors;
  radius: ThemeRadius;
  spacing: ThemeSpacing;
  fonts: ThemeFonts;
}

export const lightColors: ThemeColors = {
  bg: '#F6F5F1',
  surface: '#FFFFFF',
  surface2: '#EFEEE9',
  surface3: '#E5E3DC',
  line: 'rgba(33,30,27,.08)',
  lineStrong: 'rgba(33,30,27,.16)',
  fg: '#211E1B',
  fg2: '#57524C',
  fg3: '#736D65',
  accent: '#C43E0A',
  onAccent: '#FFFFFF',
  success: '#187A3E',
  successSoft: 'rgba(24,122,62,.10)',
  pending: '#2568C4',
  pendingSoft: 'rgba(37,104,196,.10)',
  danger: '#C4342B',
  dangerSoft: 'rgba(196,52,43,.10)',
  scrim: 'rgba(33,28,23,.45)',
};

export const darkColors: ThemeColors = {
  bg: '#131214',
  surface: '#1B1A1E',
  surface2: '#232227',
  surface3: '#2E2C32',
  line: 'rgba(255,255,255,.08)',
  lineStrong: 'rgba(255,255,255,.16)',
  fg: '#F3F0EB',
  fg2: '#BDB8B1',
  fg3: '#928E88',
  accent: '#FF8A3D',
  onAccent: '#1A1108',
  success: '#5BD68F',
  successSoft: 'rgba(91,214,143,.14)',
  pending: '#7AB8FF',
  pendingSoft: 'rgba(122,184,255,.15)',
  danger: '#FF6259',
  dangerSoft: 'rgba(255,98,89,.15)',
  scrim: 'rgba(9,8,10,.62)',
};

const baseRadius: ThemeRadius = { card: 20, item: 18, thumb: 12, pill: 999, dialog: 24 };

const spacing: ThemeSpacing = { page: 16, gap: 10, gap12: 12 };

/** 数字字体：安卓用系统窄体，iOS 回落到 DIN，未命中时系统自动回落。 */
const numFont = Platform.select({ android: 'sans-serif-condensed', ios: 'DIN Alternate', default: undefined });

const fonts: ThemeFonts = { body: undefined, num: numFont };

export const lightTheme: ThemeTokens = {
  colors: lightColors,
  radius: baseRadius,
  spacing,
  fonts,
};

export const darkTheme: ThemeTokens = {
  colors: darkColors,
  radius: baseRadius,
  spacing,
  fonts,
};

/** 主题上下文值：模式、生效主题与当前 Token。 */
export interface ThemeContextValue {
  mode: ThemeMode;
  themeName: ThemeName;
  isDark: boolean;
  tokens: ThemeTokens;
  setMode: (mode: ThemeMode) => void;
}

/** 默认值保证组件在 Provider 外也能渲染（测试/异常兜底）。 */
export const ThemeContext = createContext<ThemeContextValue>({
  mode: 'system',
  themeName: 'light',
  isDark: false,
  tokens: lightTheme,
  setMode: () => undefined,
});

export function useTheme(): ThemeContextValue {
  return useContext(ThemeContext);
}

/** 纯函数：按用户选择与系统 scheme 解析生效主题。 */
export function resolveThemeName(
  mode: ThemeMode,
  systemScheme: 'light' | 'dark' | null | undefined,
): ThemeName {
  if (mode === 'light' || mode === 'dark') {
    return mode;
  }
  return systemScheme === 'dark' ? 'dark' : 'light';
}

/* ===== 旧代码过渡兼容常量（新代码请用 useTheme） ===== */

