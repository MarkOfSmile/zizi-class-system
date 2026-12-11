/**
 * 邀请码卡片：邀请码、二维码、复制/保存/分享。
 */
import * as Clipboard from 'expo-clipboard';
import React, { useMemo, useRef } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import QRCode from 'react-native-qrcode-svg';
import { saveOrShareView, type ViewRef } from '../../media';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';
import { Card } from '../base/Card';
import { SecondaryButton } from '../base/Buttons';

export interface InviteCodeCardProps {
  className: string;
  inviteCode: string;
}

export function InviteCodeCard({ className, inviteCode }: InviteCodeCardProps) {
  const { tokens } = useTheme();
  const toast = useToast();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const cardRef = useRef<ViewRef>(null);

  const copy = async () => {
    await Clipboard.setStringAsync(inviteCode);
    toast('邀请码已复制');
  };

  const saveOrShare = async (action: 'save' | 'share') => {
    const result = await saveOrShareView(cardRef, action);
    toast(result.message);
  };

  return (
    <Card padding={16} style={styles.card}>
      <View ref={cardRef} collapsable={false} style={styles.capture}>
        <Text style={styles.className}>{className}</Text>
        <View style={styles.qrWrap}>
          <QRCode value={inviteCode} size={168} backgroundColor="#FFFFFF" color="#211E1B" />
        </View>
        <Text style={styles.codeLabel}>邀请码</Text>
        <Text style={styles.code}>{inviteCode}</Text>
        <Text style={styles.hint}>请把邀请码发给学生，学生在「加入班级」输入</Text>
      </View>
      <View style={styles.actions}>
        <SecondaryButton title="复制邀请码" compact onPress={() => void copy()} style={styles.action} />
        <SecondaryButton title="保存二维码" compact onPress={() => void saveOrShare('save')} style={styles.action} />
        <SecondaryButton title="分享" compact onPress={() => void saveOrShare('share')} style={styles.action} />
      </View>
    </Card>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    card: { gap: 12 },
    capture: { alignItems: 'center', gap: 6, backgroundColor: '#FFFFFF', borderRadius: 16, padding: 16 },
    className: { fontSize: 15, fontWeight: '600', color: '#211E1B' },
    qrWrap: { marginVertical: 6, padding: 8, backgroundColor: '#FFFFFF' },
    codeLabel: { fontSize: 11, color: '#736D65' },
    code: {
      fontSize: 26,
      lineHeight: 32,
      fontWeight: '700',
      letterSpacing: 4,
      color: '#211E1B',
      fontVariant: ['tabular-nums'],
    },
    hint: { marginTop: 2, fontSize: 10, color: '#736D65', textAlign: 'center' },
    actions: { flexDirection: 'row', gap: 8 },
    action: { flex: 1, paddingHorizontal: 8 },
  });
}
