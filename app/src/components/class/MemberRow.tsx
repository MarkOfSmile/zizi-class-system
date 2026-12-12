/**
 * 班级成员行：姓名、加入状态与老师操作。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import type { ClassMember } from '../../api/types';
import { useTheme } from '../../ui/theme';
import { StatusTag } from '../base/Tags';

export interface MemberRowProps {
  member: ClassMember;
  actions?: boolean;
  onPress?: () => void;
  onNudge?: () => void;
  onRename?: () => void;
  onRemove?: () => void;
}

export function MemberRow({ member, actions, onPress, onNudge, onRename, onRemove }: MemberRowProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const pending = member.joined && member.pendingHomework === true;
  return (
    <View style={styles.row}>
      <Pressable
        onPress={onPress}
        disabled={!onPress}
        style={({ pressed }) => [styles.mainTouch, pressed && onPress && styles.mainPressed]}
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
        {onPress ? <Text style={styles.chev}>›</Text> : null}
      </Pressable>
      {actions || (onNudge && pending) ? (
        <View style={styles.actions}>
          {onNudge && pending ? (
            <Pressable onPress={onNudge} hitSlop={8}>
              <Text style={styles.action}>催办</Text>
            </Pressable>
          ) : null}
          {actions && onRename ? (
            <Pressable onPress={onRename} hitSlop={8}>
              <Text style={styles.action}>改名</Text>
            </Pressable>
          ) : null}
          {actions && onRemove ? (
            <Pressable onPress={onRemove} hitSlop={8}>
              <Text style={[styles.action, styles.danger]}>移出</Text>
            </Pressable>
          ) : null}
        </View>
      ) : null}
    </View>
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
    mainTouch: { flex: 1, flexDirection: 'row', alignItems: 'center', gap: 10, minHeight: 40 },
    mainPressed: { opacity: 0.65 },
    chev: { fontSize: 20, color: tokens.colors.fg3, marginTop: -1 },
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
    actions: { flexDirection: 'row', gap: 14 },
    action: { fontSize: 12, fontWeight: '600', color: tokens.colors.accent },
    danger: { color: tokens.colors.danger },
  });
}
