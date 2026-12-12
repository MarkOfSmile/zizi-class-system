import type { ReactNode } from 'react';
import { ArrowLeftOutlined } from '@ant-design/icons';
import { Button, Space, Typography } from 'antd';

interface PageHeaderProps {
  title: string;
  description?: string;
  extra?: ReactNode;
  onBack?: () => void;
}

export function PageHeader({ title, description, extra, onBack }: PageHeaderProps) {
  return (
    <div className="page-header">
      <div className="page-header-main">
        <Space align="center" size={12}>
          {onBack ? (
            <Button aria-label="返回" icon={<ArrowLeftOutlined />} onClick={onBack} />
          ) : null}
          <Typography.Title level={4} style={{ margin: 0 }}>
            {title}
          </Typography.Title>
        </Space>
        {description ? (
          <Typography.Text type="secondary" className="page-header-description">
            {description}
          </Typography.Text>
        ) : null}
      </div>
      {extra ? <div className="page-header-extra">{extra}</div> : null}
    </div>
  );
}
