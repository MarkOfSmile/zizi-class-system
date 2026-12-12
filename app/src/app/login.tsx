/**
 * 登录页：手机号 + 密码登录/注册合一，默认密码 111111。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useEffect, useMemo, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { authApi } from '../api/auth';
import { errorMessage } from '../api/client';
import { Page, PrimaryButton, TextField } from '../components/base';
import { useSession } from '../session/SessionProvider';
import { useToast } from '../ui/feedback';
import { useTheme } from '../ui/theme';

const PHONE_PATTERN = /^1[3-9]\d{9}$/;

export default function LoginScreen() {
  const router = useRouter();
  const toast = useToast();
  const { signIn, session } = useSession();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const params = useLocalSearchParams<{ expired?: string }>();
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('111111');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (session) {
      router.replace('/');
    }
  }, [session, router]);

  useEffect(() => {
    if (params.expired === '1') {
      toast('登录已过期，请重新登录');
    }
  }, [params.expired, toast]);

  const submit = async () => {
    setError('');
    const trimmed = phone.trim();
    if (!trimmed) {
      setError('请输入手机号');
      return;
    }
    if (!PHONE_PATTERN.test(trimmed)) {
      setError('请输入正确的手机号');
      return;
    }
    if (!password.trim()) {
      setError('请输入密码');
      return;
    }
    setSubmitting(true);
    try {
      const result = await authApi.phoneLogin(trimmed, password.trim());
      await signIn(result);
      router.replace('/');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Page contentStyle={styles.content}>
      <View style={styles.brand}>
        <View style={styles.logo}>
          <Text style={styles.logoText}>S</Text>
        </View>
        <Text style={styles.brandName}>zizi英语</Text>
      </View>

      <Text style={styles.title}>手机号 + 密码{'\n'}登录</Text>
      <Text style={styles.subtitle}>
        默认密码 111111，未注册的手机号将自动创建账号。登录即表示同意用户协议与隐私政策。
      </Text>

      <View style={styles.form}>
        <TextField
          label="手机号"
          value={phone}
          onChangeText={(text) => {
            setPhone(text.replace(/[^0-9]/g, ''));
            if (error) {
              setError('');
            }
          }}
          placeholder="请输入手机号"
          keyboardType="number-pad"
          maxLength={11}
          editable={!submitting}
          error={error || undefined}
        />
        <TextField
          label="密码"
          value={password}
          onChangeText={(text) => {
            setPassword(text);
            if (error) {
              setError('');
            }
          }}
          placeholder="请输入密码"
          secureTextEntry
          textContentType="password"
          editable={!submitting}
        />
        <PrimaryButton
          title="登录 / 注册"
          onPress={submit}
          loading={submitting}
          block
          style={styles.loginButton}
        />
      </View>

      <Text style={styles.note}>登录后进入笔记列表；示例数据可随时删除重建。</Text>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    content: {
      flexGrow: 1,
      paddingHorizontal: 24,
      paddingBottom: 28,
    },
    brand: { flexDirection: 'row', alignItems: 'center', gap: 10, marginTop: 52 },
    logo: {
      width: 38,
      height: 38,
      borderRadius: 12,
      backgroundColor: tokens.colors.accent,
      alignItems: 'center',
      justifyContent: 'center',
    },
    logoText: { color: tokens.colors.onAccent, fontSize: 20, fontWeight: '700' },
    brandName: { fontSize: 16, fontWeight: '700', color: tokens.colors.fg, letterSpacing: 1 },
    title: {
      marginTop: 44,
      fontSize: 30,
      lineHeight: 40,
      fontWeight: '700',
      color: tokens.colors.fg,
      letterSpacing: 0.5,
    },
    subtitle: {
      marginTop: 14,
      fontSize: 13,
      lineHeight: 22,
      color: tokens.colors.fg2,
    },
    form: { marginTop: 40, gap: 18 },
    loginButton: { marginTop: 8 },
    note: { marginTop: 'auto', paddingTop: 32, fontSize: 11, lineHeight: 18, color: tokens.colors.fg3 },
  });
}
