/**
 * 图标色板：给「一行一色」的入口图标着色（管理入口、操作弹层）。
 *
 * <p>每个色相按明暗主题各给一个主色，浅底由主色加透明度得出。accent / green / blue /
 * danger / slate 直接取语义 Token，保证与主题同步；其余色相为本色板补充。
 */
import { darkColors, lightColors, type ThemeName } from './theme';

export type IconTone =
  | 'accent'
  | 'amber'
  | 'green'
  | 'teal'
  | 'blue'
  | 'indigo'
  | 'violet'
  | 'rose'
  | 'slate'
  | 'danger';

export interface IconToneColors {
  /** 图标描边 */
  color: string;
  /** 图标底块（主色低透明度） */
  soft: string;
}

const TONE_COLORS: Record<ThemeName, Record<IconTone, string>> = {
  light: {
    accent: lightColors.accent,
    amber: '#B45309',
    green: lightColors.success,
    teal: '#0F766E',
    blue: lightColors.pending,
    indigo: '#4C51BF',
    violet: '#7C3AAE',
    rose: '#BE2F6D',
    slate: lightColors.fg2,
    danger: lightColors.danger,
  },
  dark: {
    accent: darkColors.accent,
    amber: '#F2B04A',
    green: darkColors.success,
    teal: '#45C4B8',
    blue: darkColors.pending,
    indigo: '#8F95FF',
    violet: '#C58CF2',
    rose: '#FF7AB2',
    slate: darkColors.fg2,
    danger: darkColors.danger,
  },
};

/** 浅底透明度：深色主题稍浓，保证底块在深底上可辨。 */
const SOFT_ALPHA: Record<ThemeName, number> = { light: 0.12, dark: 0.16 };

/** `#RRGGBB` 转等透明度的 `rgba()`。 */
function withAlpha(hex: string, alpha: number): string {
  const value = Number.parseInt(hex.slice(1), 16);
  const r = (value >> 16) & 255;
  const g = (value >> 8) & 255;
  const b = value & 255;
  return `rgba(${r},${g},${b},${alpha})`;
}

/** 取指定色相在当前主题下的描边色与浅底色。 */
export function iconToneColors(tone: IconTone, themeName: ThemeName): IconToneColors {
  const color = TONE_COLORS[themeName][tone];
  return { color, soft: withAlpha(color, SOFT_ALPHA[themeName]) };
}
