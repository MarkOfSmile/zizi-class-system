/**
 * 分段控件：胶囊底 + 选中项浮起。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View, type StyleProp, type ViewStyle } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface SegmentedOption<T extends string> {
  value: T;
  label: string;
}

export interface SegmentedProps<T extends string> {
  options: SegmentedOption<T>[];
  value: T;
  onChange: (next: T) => void;
  style?: StyleProp<ViewStyle>;
}

export function Segmented<T extends string>({ options, value, onChange, style }: SegmentedProps<T>) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  return (
    <View style={[styles.wrap, style]}>
      {options.map((option) => {
        const active = option.value === value;
        return (
          <Pressable
            key={option.value}
            accessibilityRole="button"
            accessibilityState={{ selected: active }}
            onPress={() => {
              if (!active) {
                onChange(option.value);
              }
            }}
            style={[styles.item, active && styles.itemActive]}
          >
            <Text style={[styles.label, active && styles.labelActive]} numberOfLines={1}>
              {option.label}
            </Text>
          </Pressable>
        );
      })}
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    wrap: {
      flexDirection: 'row',
      alignItems: 'center',
      alignSelf: 'flex-start',
      gap: 2,
      padding: 3,
      borderRadius: tokens.radius.pill,
      backgroundColor: tokens.colors.surface2,
    },
    item: {
      minHeight: 30,
      paddingHorizontal: 12,
      borderRadius: tokens.radius.pill,
      alignItems: 'center',
      justifyContent: 'center',
    },
    itemActive: {
      backgroundColor: tokens.colors.surface,
      borderWidth: StyleSheet.hairlineWidth,
      borderColor: tokens.colors.lineStrong,
    },
    label: { fontSize: 13, color: tokens.colors.fg3 },
    labelActive: { color: tokens.colors.fg, fontWeight: '600' },
  });
}
