/**
 * 班级成员行：姓名、加入状态与作业完成状态。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { ClassMember } from '../../api/types';
import { useTheme } from '../../ui/theme';
import { StatusTag } from '../base/Tags';

export interface MemberRowProps {
  member: ClassMember;
  onPress?: () => void;
  /** 创建者打开成员操作（改名/移出）。 */
  onMore?: () => void;
}

export function MemberRow({ member, onPress, onMore }: MemberRowProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const pending = member.joined && member.pendingHomework === true;
  return (
    <Pressable
      onPress={onPress}
      disabled={!onPress}
      style={({ pressed }) => [styles.row, pressed && onPress && styles.rowPressed]}
    >
      <View style={styles.avatar}>
        <Text style={styles.avatarText}>{member.displayName.slice(0, 1)}</Text>
      </View>
      <View style={styles.main}>
        <Text style={styles.name} numberOfLines={1}>
          {member.displayName}
        </Text>
        <StatusTag tone={!member.joined ? 'neutral' : pending ? 'pending' : 'success'}>
          {!member.joined ? '待加入' : pending ? '待完成' : '已完成'}
        </StatusTag>
      </View>
      {onMore ? (
        <Pressable onPress={onMore} hitSlop={10} accessibilityLabel="成员操作">
          <Text style={styles.more}>⋯</Text>
        </Pressable>
      ) : null}
      {onPress ? <Text style={styles.chev}>›</Text> : null}
    </Pressable>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    row: {
      minHeight: 60,
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingHorizontal: 14,
      paddingVertical: 10,
      borderTopWidth: StyleSheet.hairlineWidth,
      borderTopColor: tokens.colors.line,
    },
    rowPressed: { backgroundColor: tokens.colors.surface2 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
    more: { fontSize: 20, fontWeight: '700', color: tokens.colors.fg3, paddingHorizontal: 4 },
    avatar: {
      width: 34,
      height: 34,
      borderRadius: 17,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface3,
    },
    avatarText: { fontSize: 15, fontWeight: '600', color: tokens.colors.fg2 },
    main: { flex: 1, gap: 4 },
    name: { fontSize: 14, fontWeight: '600', color: tokens.colors.fg },
  });
}
