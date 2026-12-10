/**
 * 线性图标集（24 viewBox，线宽 1.7，圆头圆角），由调用方传 `color` 着色。
 */
import React from 'react';
import type { ColorValue } from 'react-native';
import { Circle, Path, Rect, Svg } from 'react-native-svg';

export type IconName =
  | 'bell'
  | 'script'
  | 'layers'
  | 'image'
  | 'film'
  | 'activity'
  | 'users'
  | 'user'
  | 'userPlus'
  | 'userMinus'
  | 'qr'
  | 'pin'
  | 'trash'
  | 'expand'
  | 'megaphone'
  | 'settings'
  | 'crown'
  | 'logout'
  | 'shield'
  | 'wave'
  | 'download'
  | 'search'
  | 'plus'
  | 'coin'
  | 'info'
  | 'alert'
  | 'chat'
  | 'sparkle'
  | 'layout'
  | 'sliders'
  | 'play';

/** 圆：[cx, cy, r] */
type CircleShape = [number, number, number];
/** 矩形：[x, y, width, height, rx] */
type RectShape = [number, number, number, number, number];

interface IconShape {
  /** 描边路径 */
  paths?: string[];
  circles?: CircleShape[];
  rects?: RectShape[];
  /** 主色实心路径（不描边） */
  solidPaths?: string[];
  /** 主色实心圆（不描边） */
  solidCircles?: CircleShape[];
}

/** 默认显示尺寸。 */
const ICON_SIZE = 24;

const ICONS: Record<IconName, IconShape> = {
  bell: {
    paths: [
      'M6.2 9.6a5.8 5.8 0 0 1 11.6 0c0 3.9 1.3 5.2 1.9 5.8H4.3c.6-.6 1.9-1.9 1.9-5.8z',
      'M10.1 18.7a2.1 2.2 0 0 0 3.8 0',
    ],
  },
  script: {
    rects: [[5.5, 3.5, 13, 17, 2.5]],
    paths: ['M9 8.2h6', 'M9 12h6', 'M9 15.8h3.6'],
  },
  layers: {
    paths: [
      'm12 3.6 8.4 4.3L12 12.2 3.6 7.9z',
      'm3.6 12.3 8.4 4.6 8.4-4.6',
      'm3.6 16.6 8.4 4.6 8.4-4.6',
    ],
  },
  image: {
    rects: [[4, 5, 16, 14, 2.5]],
    circles: [[9, 10, 1.6]],
    paths: ['m5 17 4.2-4.2 3 3 2.6-2.4L19 17'],
  },
  film: {
    rects: [[3.5, 4.5, 17, 15, 3.5]],
    solidPaths: ['M10.4 9.1v5.8l4.9-2.9z'],
  },
  activity: {
    paths: ['M3.5 12.6h3.3l2.5-6.4 4.1 11.6 2.6-6.5h4.5'],
  },
  users: {
    circles: [[9.5, 8.5, 3.3]],
    paths: [
      'M3.6 19.3c.5-3.4 3-5.3 5.9-5.3s5.4 1.9 5.9 5.3',
      'M15.3 5.7a3.3 3.3 0 0 1 0 5.6',
      'M17.3 14.3c1.8.7 2.9 2.4 3.1 5',
    ],
  },
  user: {
    circles: [[12, 8, 3.4]],
    paths: ['M5 20c.7-3.8 3.4-5.6 7-5.6s6.3 1.8 7 5.6'],
  },
  userPlus: {
    circles: [[9.5, 8.5, 3.3]],
    paths: ['M3.6 19.3c.5-3.4 3-5.3 5.9-5.3 1.2 0 2.3.3 3.2.9', 'M16.5 14v6M13.5 17h6'],
  },
  userMinus: {
    circles: [[9.5, 8.5, 3.3]],
    paths: ['M3.6 19.3c.5-3.4 3-5.3 5.9-5.3 1.2 0 2.3.3 3.2.9', 'M13.5 17h6'],
  },
  qr: {
    rects: [
      [4, 4, 6, 6, 1],
      [14, 4, 6, 6, 1],
      [4, 14, 6, 6, 1],
    ],
    paths: ['M14 14h2v2h-2zM18 14h2v6h-6v-2M14 20h2'],
  },
  pin: {
    paths: ['M9.2 4h5.6l-.7 5 2.7 2.7H7.2L9.9 9z', 'M12 11.7V20'],
  },
  trash: {
    paths: [
      'M5 7h14M9 7V5.5A1.5 1.5 0 0 1 10.5 4h3A1.5 1.5 0 0 1 15 5.5V7',
      'M7 7l.8 12a1.5 1.5 0 0 0 1.5 1.4h5.4A1.5 1.5 0 0 0 16.2 19L17 7',
    ],
  },
  expand: {
    paths: ['M4.5 9.5v-5h5', 'M14.5 4.5h5v5', 'M4.5 14.5v5h5', 'M14.5 19.5h5v-5'],
  },
  megaphone: {
    paths: [
      'M4 10.6v2.8a1.4 1.4 0 0 0 1.4 1.4H8l8.4 4V5.2L8 9.2H5.4A1.4 1.4 0 0 0 4 10.6z',
      'M8 14.8v4',
      'M19.2 9.9a2.8 2.8 0 0 1 0 4.2',
    ],
  },
  settings: {
    circles: [[12, 12, 3.2]],
    paths: [
      'M12 3.5v2M12 18.5v2M3.5 12h2M18.5 12h2M6 6l1.4 1.4M16.6 16.6 18 18M18 6l-1.4 1.4M7.4 16.6 6 18',
    ],
  },
  crown: {
    paths: ['m4 8 4 3 4-6 4 6 4-3-1.6 9H5.6z', 'M6 20h12'],
  },
  logout: {
    paths: [
      'M10 5H6.5A1.5 1.5 0 0 0 5 6.5v11A1.5 1.5 0 0 0 6.5 19H10',
      'M14 8.5 17.5 12 14 15.5',
      'M10.5 12h7',
    ],
  },
  shield: {
    paths: ['M12 3.5 19 6v5.4c0 4.4-2.9 7.5-7 9.1-4.1-1.6-7-4.7-7-9.1V6z', 'm9 12 2.1 2.1 4-4'],
  },
  wave: {
    paths: ['M4 10.5v3', 'M8 7.5v9', 'M12 4.5v15', 'M16 7.5v9', 'M20 10.5v3'],
  },
  download: {
    paths: ['M12 3.5v11', 'm7.8 10.6 4.2 4.2 4.2-4.2', 'M4.5 18.5h15'],
  },
  search: {
    circles: [[11, 11, 6.3]],
    paths: ['m15.8 15.8 4 4'],
  },
  plus: {
    paths: ['M12 6.5v11M6.5 12h11'],
  },
  coin: {
    circles: [[12, 12, 8.4], [12, 12, 3.8]],
  },
  info: {
    circles: [[12, 12, 8.4]],
    paths: ['M12 11v5.4M12 7.6h.01'],
  },
  alert: {
    paths: ['M12 4 21 20H3z', 'M12 10v4M12 17v.5'],
  },
  chat: {
    paths: ['M21 11.5a8 8 0 0 1-8 8H7l-4 2.5.8-4.6A8 8 0 1 1 21 11.5Z'],
    solidCircles: [[8.5, 11.5, 1], [12, 11.5, 1], [15.5, 11.5, 1]],
  },
  sparkle: {
    paths: ['M11 3.6l1.8 4.8 4.8 1.8-4.8 1.8L11 16.8l-1.8-4.8-4.8-1.8 4.8-1.8z'],
    solidPaths: ['M18.3 14.6l.9 2.3 2.3.9-2.3.9-.9 2.3-.9-2.3-2.3-.9 2.3-.9z'],
  },
  layout: {
    paths: ['M4 5h16v14H4zM4 10h16M10 10v9'],
  },
  sliders: {
    paths: ['M4 7h16', 'M4 12h16', 'M4 17h16'],
    solidCircles: [[9, 7, 2.2], [15, 12, 2.2], [8, 17, 2.2]],
  },
  play: {
    solidPaths: ['M9 6.2v11.6l9.6-5.8z'],
  },
};

export interface IconProps {
  name: IconName;
  /** 描边与实心色 */
  color: ColorValue;
  /** 显示尺寸，默认 24。 */
  size?: number;
}

export function Icon({ name, color, size = ICON_SIZE }: IconProps) {
  const shape = ICONS[name];
  const stroke = {
    fill: 'none',
    stroke: color,
    strokeWidth: 1.7,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
  };
  const solid = { fill: color, stroke: 'none' };
  return (
    <Svg width={size} height={size} viewBox="0 0 24 24">
      {shape.paths?.map((d) => (
        <Path key={d} d={d} {...stroke} />
      ))}
      {shape.circles?.map(([cx, cy, r]) => (
        <Circle key={`c${cx},${cy}`} cx={cx} cy={cy} r={r} {...stroke} />
      ))}
      {shape.rects?.map(([x, y, width, height, rx]) => (
        <Rect key={`r${x},${y}`} x={x} y={y} width={width} height={height} rx={rx} {...stroke} />
      ))}
      {shape.solidPaths?.map((d) => (
        <Path key={`s${d}`} d={d} {...solid} />
      ))}
      {shape.solidCircles?.map(([cx, cy, r]) => (
        <Circle key={`f${cx},${cy}`} cx={cx} cy={cy} r={r} {...solid} />
      ))}
    </Svg>
  );
}
