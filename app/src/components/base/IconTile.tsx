/**
 * 图标底块：色相浅底 + 同色线性图标，用于入口行、动态、公告等「一行一色」的场景。
 */
import React from 'react';
import { StyleSheet, View } from 'react-native';
import { iconToneColors, type IconTone } from '../../ui/iconTones';
import { useTheme } from '../../ui/theme';
import { Icon, type IconName } from './Icon';

export interface IconTileProps {
  icon: IconName;
  tone: IconTone;
  /** 底块边长，默认 40。 */
  size?: number;
  /** 底块圆角，默认 12。 */
  radius?: number;
  /** 图标尺寸，默认 24。 */
  iconSize?: number;
}

export function IconTile({ icon, tone, size = 40, radius = 12, iconSize = 24 }: IconTileProps) {
  const { themeName } = useTheme();
  const colors = iconToneColors(tone, themeName);
  return (
    <View
      style={[
        styles.tile,
        { width: size, height: size, borderRadius: radius, backgroundColor: colors.soft },
      ]}
    >
      <Icon name={icon} color={colors.color} size={iconSize} />
    </View>
  );
}

const styles = StyleSheet.create({
  tile: { flexShrink: 0, alignItems: 'center', justifyContent: 'center' },
});
