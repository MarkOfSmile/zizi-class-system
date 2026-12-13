/**
 * 主 Tab 布局：首页、作业与我的；未登录统一跳转登录页。
 */
import { Redirect, Tabs } from 'expo-router';
import { LoadingScreen, Icon } from '../../components/base';
import { useSession } from '../../session/SessionProvider';
import { useTheme } from '../../ui/theme';

export default function TabsLayout() {
  const { loading, session } = useSession();
  const { tokens } = useTheme();

  if (loading) {
    return <LoadingScreen text="正在恢复登录状态…" />;
  }
  if (!session) {
    return <Redirect href="/login" />;
  }

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: tokens.colors.accent,
        tabBarInactiveTintColor: tokens.colors.fg3,
        tabBarStyle: {
          backgroundColor: tokens.colors.surface,
          borderTopColor: tokens.colors.line,
        },
        tabBarLabelStyle: { fontSize: 11 },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: '首页',
          tabBarIcon: ({ color, size }) => <Icon name="layout" color={color} size={size} />,
        }}
      />
      <Tabs.Screen
        name="assignments"
        options={{
          title: '作业',
          tabBarIcon: ({ color, size }) => <Icon name="script" color={color} size={size} />,
        }}
      />
      <Tabs.Screen
        name="me"
        options={{
          title: '我的',
          tabBarIcon: ({ color, size }) => <Icon name="user" color={color} size={size} />,
        }}
      />
    </Tabs>
  );
}
