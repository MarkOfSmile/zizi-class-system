import { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Card,
  Descriptions,
  Form,
  Input,
  Modal,
  Space,
  Spin,
  Table,
  Tag,
  Typography,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate, useParams } from 'react-router-dom';
import {
  deleteClass,
  getClass,
  regenerateInviteCode,
  renameClass,
} from '../../api/classes';
import { errorMessage } from '../../api/client';
import type { AdminClassDetail, AdminClassMember } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import { formatDateTime } from '../../utils/format';

interface RenameFormValues {
  name: string;
}

export function ClassDetailPage() {
  const { id = '' } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [detail, setDetail] = useState<AdminClassDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [renameOpen, setRenameOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [form] = Form.useForm<RenameFormValues>();

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setDetail(await getClass(id));
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void load();
  }, [load]);

  const openRename = () => {
    form.setFieldsValue({ name: detail?.name ?? '' });
    setRenameOpen(true);
  };

  const handleRename = async () => {
    const values = await form.validateFields();
    setSaving(true);
    try {
      await renameClass(id, values.name.trim());
      message.success('班级名称已更新');
      setRenameOpen(false);
      await load();
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setSaving(false);
    }
  };

  const handleRegenerate = () => {
    Modal.confirm({
      title: '重新生成邀请码',
      content: '生成后旧邀请码立即失效，学生需要改用新邀请码加入班级。',
      okText: '生成',
      cancelText: '取消',
      onOk: async () => {
        try {
          const updated = await regenerateInviteCode(id);
          setDetail((current) => (
            current ? { ...current, inviteCode: updated.inviteCode } : current
          ));
          message.success(`新邀请码：${updated.inviteCode}`);
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  const handleDelete = () => {
    if (!detail) {
      return;
    }
    Modal.confirm({
      title: '删除班级',
      content: `确定删除「${detail.name}」？班级成员、作业关联与周汇总会被移除，历史作业主体保留。`,
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await deleteClass(id);
          message.success('班级已删除');
          navigate('/classes');
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  const columns: ColumnsType<AdminClassMember> = [
    { title: '姓名', dataIndex: 'displayName', width: 160 },
    {
      title: '状态',
      dataIndex: 'joined',
      width: 100,
      render: (joined: boolean) => (
        joined ? <Tag color="green">已加入</Tag> : <Tag>待加入</Tag>
      ),
    },
    {
      title: '手机号',
      width: 150,
      render: (_, row) => row.phone ?? '—',
    },
    {
      title: '昵称',
      width: 160,
      render: (_, row) => row.nickname ?? '—',
    },
    {
      title: '加入时间',
      dataIndex: 'joinedAt',
      width: 180,
      render: (value: string | null) => formatDateTime(value),
    },
  ];

  if (loading) {
    return <Spin tip="班级加载中" />;
  }

  return (
    <>
      <PageHeader
        title={detail?.name ?? '班级详情'}
        description="查看班级教师、邀请码与成员；支持改名、重新生成邀请码和删除班级。"
        onBack={() => navigate('/classes')}
        extra={
          <Space>
            <Button onClick={handleRegenerate}>重新生成邀请码</Button>
            <Button onClick={openRename}>改名</Button>
            <Button danger onClick={handleDelete}>
              删除班级
            </Button>
          </Space>
        }
      />
      {error ? (
        <Alert
          type="error"
          showIcon
          message="班级详情加载失败"
          description={error}
          action={<Button onClick={() => void load()}>重试</Button>}
          style={{ marginBottom: 16 }}
        />
      ) : null}
      {detail ? (
        <Card style={{ marginBottom: 16 }}>
          <Descriptions column={3} size="small">
            <Descriptions.Item label="创建老师">{detail.teacherNickname}</Descriptions.Item>
            <Descriptions.Item label="创建老师手机号">{detail.teacherPhone}</Descriptions.Item>
            <Descriptions.Item label="邀请码">
              <Typography.Text copyable>{detail.inviteCode}</Typography.Text>
            </Descriptions.Item>
            <Descriptions.Item label="成员总数">{detail.memberCount}</Descriptions.Item>
            <Descriptions.Item label="已加入">{detail.joinedCount}</Descriptions.Item>
            <Descriptions.Item label="创建时间">
              {formatDateTime(detail.createdAt)}
            </Descriptions.Item>
          </Descriptions>
        </Card>
      ) : null}
      <Card title="班级教师" style={{ marginBottom: 16 }}>
        <Space direction="vertical" size={10}>
          {(detail?.teachers ?? []).map((teacher) => (
            <Space key={teacher.userId} size={10}>
              <Typography.Text strong>
                {teacher.nickname || teacher.phone || teacher.userId}
              </Typography.Text>
              <Tag color={teacher.owner ? 'blue' : 'green'}>
                {teacher.owner ? '创建者' : '教师'}
              </Tag>
              <Typography.Text type="secondary">{teacher.phone ?? '—'}</Typography.Text>
            </Space>
          ))}
        </Space>
      </Card>
      <Card title="成员名单">
        <Table<AdminClassMember>
          rowKey="id"
          columns={columns}
          dataSource={detail?.members ?? []}
          pagination={false}
          size="middle"
          locale={{ emptyText: '暂无成员' }}
        />
      </Card>
      <Modal
        title="修改班级名称"
        open={renameOpen}
        onOk={() => void handleRename()}
        onCancel={() => setRenameOpen(false)}
        confirmLoading={saving}
        okText="保存"
        cancelText="取消"
        forceRender
      >
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item
            label="班级名称"
            name="name"
            rules={[
              { required: true, whitespace: true, message: '请填写班级名称' },
              { max: 20, message: '班级名称不超过 20 个字' },
            ]}
          >
            <Input maxLength={20} showCount placeholder="请输入班级名称" />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
