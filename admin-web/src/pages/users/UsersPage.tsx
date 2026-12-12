import { useCallback, useEffect, useState } from 'react';
import { Alert, Button, Input, Modal, Switch, Table, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { errorMessage } from '../../api/client';
import { deleteUser, listUsers, setUserTeacher } from '../../api/users';
import type { AdminUser } from '../../api/types';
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
      width: 90,
      render: (_, user) => (
        <Button type="link" danger onClick={() => handleDelete(user)}>
          删除
        </Button>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title="用户管理"
        description="手机号首次登录默认为学生；可在此升级为教师。教师标记可随时调整，删除用户不可恢复。"
        extra={
          <Input.Search
            allowClear
            value={keywordInput}
            placeholder="手机号或昵称"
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
          scroll={{ x: 1050 }}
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
    </>
  );
}
