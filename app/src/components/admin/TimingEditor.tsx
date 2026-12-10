/**
 * 逐句时间轴：点行展开起点/终点 Slider，支持逐句试听。
 */
import Slider from '@react-native-community/slider';
import React, { useMemo, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Card, Icon } from '../base';
import { useTheme } from '../../ui/theme';
import { formatClock, type TimingRow } from './timing';

export interface TimingEditorProps {
  rows: TimingRow[];
  durationMs: number;
  onPlay: (row: TimingRow) => void;
  onChange: (sentenceId: string, patch: Partial<Pick<TimingRow, 'startMs' | 'endMs'>>) => void;
  disabled?: boolean;
}

function valueLabel(value: number): string {
  return `${formatClock(value)} · ${Math.round(value)} 毫秒`;
}

export function TimingEditor({
  rows,
  durationMs,
  onPlay,
  onChange,
  disabled,
}: TimingEditorProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [expandedSeq, setExpandedSeq] = useState<number | null>(null);

  return (
    <Card>
      {rows.map((row, index) => {
        const expanded = expandedSeq === row.seq;
        const hasRange = row.startMs !== null && row.endMs !== null;
        const rangeText = hasRange
          ? `${formatClock(row.startMs ?? 0)} – ${formatClock(row.endMs ?? 0)}`
          : '待调整';
        const startValue = Math.min(Math.max(row.startMs ?? 0, 0), durationMs);
        const endValue = Math.min(Math.max(row.endMs ?? durationMs, 0), durationMs);
        return (
          <View
            key={row.sentenceId}
            testID={`admin-audio-row-${row.seq}`}
            style={[styles.row, index > 0 && styles.rowDivider]}
          >
            <View style={styles.rowHead}>
              <Pressable
                onPress={() => setExpandedSeq(expanded ? null : row.seq)}
                accessibilityRole="button"
                accessibilityLabel={`第 ${row.seq} 句，${rangeText}`}
                accessibilityState={{ expanded }}
                style={styles.rowMain}
              >
                <View style={styles.seqBadge}>
                  <Text style={styles.seqText}>第 {row.seq} 句</Text>
                </View>
                <View style={styles.rowBody}>
                  <Text style={styles.range}>{rangeText}</Text>
                  <Text style={styles.sentenceText} numberOfLines={2}>
                    {row.text}
                  </Text>
                </View>
              </Pressable>
              <Pressable
                onPress={() => onPlay(row)}
                disabled={disabled}
                hitSlop={10}
                accessibilityRole="button"
                accessibilityLabel={`试听第 ${row.seq} 句`}
                accessibilityState={{ disabled: Boolean(disabled) }}
                style={[styles.play, disabled && styles.playDisabled]}
              >
                <Icon name="play" color={tokens.colors.accent} size={18} />
              </Pressable>
            </View>

            {expanded ? (
              <View style={styles.sliders}>
                <View style={styles.sliderBlock}>
                  <View style={styles.sliderHeader}>
                    <Text style={styles.sliderLabel}>起点</Text>
                    <Text style={styles.sliderValue}>{valueLabel(startValue)}</Text>
                  </View>
                  <Slider
                    testID={`admin-audio-start-${row.seq}`}
                    style={styles.slider}
                    minimumValue={0}
                    maximumValue={durationMs}
                    step={50}
                    value={startValue}
                    disabled={disabled}
                    minimumTrackTintColor={tokens.colors.accent}
                    maximumTrackTintColor={tokens.colors.lineStrong}
                    thumbTintColor={tokens.colors.accent}
                    onValueChange={(value) => onChange(row.sentenceId, { startMs: Math.round(value) })}
                  />
                </View>
                <View style={styles.sliderBlock}>
                  <View style={styles.sliderHeader}>
                    <Text style={styles.sliderLabel}>终点</Text>
                    <Text style={styles.sliderValue}>{valueLabel(endValue)}</Text>
                  </View>
                  <Slider
                    testID={`admin-audio-end-${row.seq}`}
                    style={styles.slider}
                    minimumValue={0}
                    maximumValue={durationMs}
                    step={50}
                    value={endValue}
                    disabled={disabled}
                    minimumTrackTintColor={tokens.colors.accent}
                    maximumTrackTintColor={tokens.colors.lineStrong}
                    thumbTintColor={tokens.colors.accent}
                    onValueChange={(value) => onChange(row.sentenceId, { endMs: Math.round(value) })}
                  />
                </View>
              </View>
            ) : null}
          </View>
        );
      })}
    </Card>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    row: { paddingHorizontal: tokens.spacing.page },
    rowDivider: {
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    rowHead: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: tokens.spacing.gap,
      paddingVertical: tokens.spacing.gap12,
    },
    rowMain: {
      flex: 1,
      minWidth: 0,
      flexDirection: 'row',
      alignItems: 'center',
      gap: tokens.spacing.gap,
    },
    seqBadge: {
      paddingHorizontal: tokens.spacing.gap,
      minHeight: 24,
      borderRadius: tokens.radius.pill,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface2,
    },
    seqText: { fontSize: 10.5, fontWeight: '600', color: tokens.colors.fg2 },
    rowBody: { flex: 1, minWidth: 0, gap: 3 },
    range: {
      fontSize: 11,
      color: tokens.colors.fg3,
      fontVariant: ['tabular-nums'],
    },
    sentenceText: { fontSize: 13.5, lineHeight: 20, color: tokens.colors.fg },
    playDisabled: { opacity: 0.45 },
    play: {
      width: 36,
      height: 36,
      borderRadius: tokens.radius.pill,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface2,
    },
    sliders: {
      gap: tokens.spacing.gap12,
      paddingBottom: tokens.spacing.gap12,
      paddingLeft: 34,
    },
    sliderBlock: { gap: 2 },
    sliderHeader: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: tokens.spacing.gap,
    },
    sliderLabel: { fontSize: 11, fontWeight: '500', color: tokens.colors.fg3 },
    sliderValue: {
      fontSize: 11,
      color: tokens.colors.fg2,
      fontVariant: ['tabular-nums'],
    },
    slider: { width: '100%', height: 34 },
  });
}
