import { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Descriptions,
  Divider,
  Drawer,
  Input,
  Modal,
  Space,
  Spin,
  Switch,
  Table,
  Tag,
  Typography,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { errorMessage } from '../../api/client';
import { deleteUser, getUser, listUsers, setUserTeacher } from '../../api/users';
import type { AdminUser, AdminUserDetail } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import { RoleTag } from '../../components/RoleTag';
import { formatDateTime } from '../../utils/format';

const PAGE_SIZE = 10;

export function UsersPage() {
  const [keywordInput, setKeywordInput] = useState('');
  const [keyword, setKeyword] = useState('');
  const [pageNum, setPageNum] = useState(1);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [updatingId, setUpdatingId] = useState<string | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [detailUserId, setDetailUserId] = useState<string | null>(null);
  const [detail, setDetail] = useState<AdminUserDetail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const result = await listUsers(keyword, pageNum, PAGE_SIZE);
      setUsers(result.records);
      setTotal(result.pageParam?.total ?? 0);
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      setLoading(false);
    }
  }, [keyword, pageNum]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleSearch = (value: string) => {
    setPageNum(1);
    setKeyword(value.trim());
  };

  const handleTeacherChange = async (user: AdminUser, teacher: boolean) => {
    setUpdatingId(user.id);
    try {
      await setUserTeacher(user.id, teacher);
      message.success(teacher ? '已设为老师' : '已取消老师');
      await load();
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setUpdatingId(null);
    }
  };

  const loadDetail = useCallback(async (id: string) => {
    setDetailLoading(true);
    setDetailError(null);
    try {
      setDetail(await getUser(id));
    } catch (reason) {
      setDetail(null);
      setDetailError(errorMessage(reason));
    } finally {
      setDetailLoading(false);
    }
  }, []);

  const openDetail = (user: AdminUser) => {
    setDetailUserId(user.id);
    setDetail(null);
    setDetailError(null);
    setDetailOpen(true);
    void loadDetail(user.id);
  };

  const handleDelete = (user: AdminUser) => {
    Modal.confirm({
      title: '删除用户',
      content: `确定删除「${user.nickname}（${user.phone}）」？删除后该手机号无法再登录，班级成员关系会被移除，历史练习与作业结果保留。`,
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await deleteUser(user.id);
          message.success('用户已删除');
          await load();
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  const columns: ColumnsType<AdminUser> = [
    { title: '手机号', dataIndex: 'phone', width: 140 },
    { title: '昵称', dataIndex: 'nickname', width: 160 },
    {
      title: '成员姓名',
      dataIndex: 'memberNames',
      width: 160,
      render: (value: string | null) => value || '—',
    },
    {
      title: '角色',
      width: 150,
      render: (_, user) => <RoleTag admin={user.admin} teacher={user.teacher} />,
    },
    {
      title: '任教班级',
      dataIndex: 'teacherClassCount',
      width: 100,
      render: (count: number) => `${count} 个`,
    },
    {
      title: '已加入班级',
      dataIndex: 'studentClassCount',
      width: 110,
      render: (count: number) => `${count} 个`,
    },
    {
      title: '注册时间',
      dataIndex: 'createdAt',
      width: 170,
      render: (value: string) => formatDateTime(value),
    },
    {
      title: '教师标记',
      width: 110,
      render: (_, user) => (
        <Switch
          checked={user.teacher}
          loading={updatingId === user.id}
          checkedChildren="老师"
          unCheckedChildren="学生"
          onChange={(checked) => void handleTeacherChange(user, checked)}
        />
      ),
    },
    {
      title: '操作',
      width: 130,
      render: (_, user) => (
        <Space size={0}>
          <Button type="link" onClick={() => openDetail(user)}>
            详情
          </Button>
          <Button type="link" danger onClick={() => handleDelete(user)}>
            删除
          </Button>
        </Space>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title="用户管理"
        description="手机号首次登录默认为学生；可在此升级为教师。教师标记可随时调整，删除用户不可恢复。「成员姓名」为用户加入班级时使用的姓名。"
        extra={
          <Input.Search
            allowClear
            value={keywordInput}
            placeholder="手机号、昵称或成员姓名"
            style={{ width: 280 }}
            onChange={(event) => setKeywordInput(event.target.value)}
            onSearch={handleSearch}
          />
        }
      />
      {error ? (
        <Alert
          type="error"
          showIcon
          message="用户列表加载失败"
          description={error}
          action={<Button onClick={() => void load()}>重试</Button>}
          style={{ marginBottom: 16 }}
        />
      ) : null}
      <div className="page-card">
        <Table<AdminUser>
          rowKey="id"
          columns={columns}
          dataSource={users}
          loading={loading}
          scroll={{ x: 1240 }}
          pagination={{
            current: pageNum,
            pageSize: PAGE_SIZE,
            total,
            showSizeChanger: false,
            showTotal: (count) => `共 ${count} 位用户`,
            onChange: (page) => setPageNum(page),
          }}
          locale={{ emptyText: '没有匹配的用户' }}
        />
      </div>
      <Drawer
        title="用户详情"
        width={520}
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
      >
        {detailLoading ? (
          <Spin />
        ) : detailError ? (
          <Alert
            type="error"
            showIcon
            message="用户详情加载失败"
            description={detailError}
            action={
              detailUserId ? (
                <Button size="small" onClick={() => void loadDetail(detailUserId)}>
                  重试
                </Button>
              ) : null
            }
          />
        ) : detail ? (
          <>
            <Descriptions column={1} size="small">
              <Descriptions.Item label="手机号">{detail.phone}</Descriptions.Item>
              <Descriptions.Item label="昵称">{detail.nickname || '—'}</Descriptions.Item>
              <Descriptions.Item label="成员姓名">{detail.memberNames || '—'}</Descriptions.Item>
              <Descriptions.Item label="角色">
                <RoleTag admin={detail.admin} teacher={detail.teacher} />
              </Descriptions.Item>
              <Descriptions.Item label="注册时间">{formatDateTime(detail.createdAt)}</Descriptions.Item>
            </Descriptions>
            <Divider style={{ margin: '16px 0' }} />
            <Typography.Title level={5} style={{ marginTop: 0 }}>
              所在班级（{detail.studentClassNames.length}）
            </Typography.Title>
            <ClassNames names={detail.studentClassNames} />
            <Typography.Title level={5} style={{ marginTop: 16 }}>
              任教班级（{detail.teacherClassNames.length}）
            </Typography.Title>
            <ClassNames names={detail.teacherClassNames} />
          </>
        ) : null}
      </Drawer>
    </>
  );
}

function ClassNames({ names }: { names: string[] }) {
  if (names.length === 0) {
    return <Typography.Text type="secondary">暂无</Typography.Text>;
  }
  return (
    <Space size={[8, 8]} wrap>
      {names.map((name, index) => (
        <Tag key={`${name}-${index}`}>{name}</Tag>
      ))}
    </Space>
  );
}
