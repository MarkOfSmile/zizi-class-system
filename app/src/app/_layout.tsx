/**
 * 根布局：主题、会话恢复、全局反馈、安全区与路由栈。
 */
import { Stack, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useEffect } from 'react';
import type { ReactNode } from 'react';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { LoadingScreen } from '../components/base';
import { SessionProvider, useSession } from '../session/SessionProvider';
import { FeedbackProvider } from '../ui/feedback';
import { useTheme } from '../ui/theme';
import { ThemeProvider } from '../ui/ThemeProvider';

/**
 * 登录态恢复门禁：恢复完成前不渲染任何路由，避免冷启动误判登录失效。
 */
function SessionGate({ children }: { children: ReactNode }) {
  const { loading } = useSession();
  if (loading) {
    return <LoadingScreen text="正在恢复登录状态…" />;
  }
  return <>{children}</>;
}

/**
 * 会话事件分流：登录过期回到登录页。
 */
function AuthBridge() {
  const { authEvent, consumeAuthEvent } = useSession();
  const router = useRouter();

  useEffect(() => {
    if (!authEvent) {
      return;
    }
    consumeAuthEvent();
    router.replace({ pathname: '/login', params: { expired: '1' } });
  }, [authEvent, consumeAuthEvent, router]);

  return null;
}

function AppFrame() {
  const { isDark, tokens } = useTheme();
  return (
    <>
      <StatusBar style={isDark ? 'light' : 'dark'} />
      <SessionGate>
        <AuthBridge />
        <Stack
          screenOptions={{
            headerShown: false,
            contentStyle: { backgroundColor: tokens.colors.bg },
            animation: 'slide_from_right',
          }}
        />
      </SessionGate>
    </>
  );
}

export default function RootLayout() {
  return (
    <SafeAreaProvider>
      <ThemeProvider>
        <SessionProvider>
          <FeedbackProvider>
            <AppFrame />
          </FeedbackProvider>
        </SessionProvider>
      </ThemeProvider>
    </SafeAreaProvider>
  );
}
