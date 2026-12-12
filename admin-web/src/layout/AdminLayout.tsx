import {
  BookOutlined,
  LogoutOutlined,
  TeamOutlined,
  UsergroupAddOutlined,
} from '@ant-design/icons';
import { Button, Layout, Menu, Space, Typography } from 'antd';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useSession } from '../auth/SessionContext';

const { Header, Sider, Content } = Layout;

const menuItems = [
  { key: '/textbooks', icon: <BookOutlined />, label: '课本资源' },
  { key: '/users', icon: <TeamOutlined />, label: '用户管理' },
  { key: '/classes', icon: <UsergroupAddOutlined />, label: '班级管理' },
];

export function AdminLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const { session, logout } = useSession();

  const selectedKey = menuItems.find(
    (item) => location.pathname === item.key || location.pathname.startsWith(`${item.key}/`),
  )?.key;

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <Layout className="admin-layout">
      <Sider theme="light" width={220} className="admin-sider">
        <div className="admin-brand">
          <div className="admin-brand-title">班级小管家</div>
          <div className="admin-brand-subtitle">管理端</div>
        </div>
        <Menu
          mode="inline"
          selectedKeys={selectedKey ? [selectedKey] : []}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header className="admin-header">
          <Typography.Text type="secondary">Web 管理端</Typography.Text>
          <Space size={16}>
            <Typography.Text>{session?.username}</Typography.Text>
            <Button icon={<LogoutOutlined />} onClick={handleLogout}>
              退出登录
            </Button>
          </Space>
        </Header>
        <Content className="admin-content">
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
