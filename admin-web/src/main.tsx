import '@ant-design/v5-patch-for-react-19';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { SessionProvider } from './auth/SessionContext';
import { AppRouter } from './router';
import './index.css';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ConfigProvider
      locale={zhCN}
      theme={{ token: { colorPrimary: '#C43E0A', borderRadius: 8 } }}
    >
      <SessionProvider>
        <AppRouter />
      </SessionProvider>
    </ConfigProvider>
  </StrictMode>,
);
