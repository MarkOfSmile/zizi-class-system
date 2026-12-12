import { useCallback, useEffect, useState } from 'react';
import { Alert, Button, Form, Input, Modal, Space, Table, Typography, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';
import { deleteClass, listClasses, renameClass } from '../../api/classes';
import { errorMessage } from '../../api/client';
import type { AdminClass } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import { formatDateTime } from '../../utils/format';

const PAGE_SIZE = 10;

interface RenameFormValues {
  name: string;
}

export function ClassesPage() {
  const navigate = useNavigate();
  const [keywordInput, setKeywordInput] = useState('');
  const [keyword, setKeyword] = useState('');
  const [pageNum, setPageNum] = useState(1);
  const [classes, setClasses] = useState<AdminClass[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [renaming, setRenaming] = useState<AdminClass | null>(null);
  const [saving, setSaving] = useState(false);
  const [form] = Form.useForm<RenameFormValues>();

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const result = await listClasses(keyword, pageNum, PAGE_SIZE);
      setClasses(result.records);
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

  const openRename = (row: AdminClass) => {
    setRenaming(row);
    form.setFieldsValue({ name: row.name });
  };

  const handleRename = async () => {
    if (!renaming) {
      return;
    }
    const values = await form.validateFields();
    setSaving(true);
    try {
      await renameClass(renaming.id, values.name.trim());
      message.success('班级名称已更新');
      setRenaming(null);
      await load();
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = (row: AdminClass) => {
    Modal.confirm({
      title: '删除班级',
      content: `确定删除「${row.name}」？班级成员、作业关联与周汇总会被移除，历史作业主体保留。`,
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await deleteClass(row.id);
          message.success('班级已删除');
          await load();
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  const columns: ColumnsType<AdminClass> = [
    { title: '班级名称', dataIndex: 'name', width: 180 },
    {
      title: '创建老师',
      width: 200,
      render: (_, row) => (
        <div>
          <div>{row.teacherNickname}</div>
          <Typography.Text type="secondary">{row.teacherPhone}</Typography.Text>
        </div>
      ),
    },
    {
      title: '邀请码',
      dataIndex: 'inviteCode',
      width: 130,
      render: (code: string) => <Typography.Text copyable>{code}</Typography.Text>,
    },
    {
      title: '成员',
      width: 120,
      render: (_, row) => `${row.memberCount} 人（已加入 ${row.joinedCount}）`,
    },
    {
      title: '创建时间',
      dataIndex: 'createdAt',
      width: 170,
      render: (value: string) => formatDateTime(value),
    },
    {
      title: '操作',
      width: 220,
      render: (_, row) => (
        <Space>
          <Button type="link" onClick={() => navigate(`/classes/${row.id}`)}>
            查看
          </Button>
          <Button type="link" onClick={() => openRename(row)}>
            改名
          </Button>
          <Button type="link" danger onClick={() => handleDelete(row)}>
            删除
          </Button>
        </Space>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title="班级管理"
        description="查看全部老师的班级，可改名、重新生成邀请码或删除班级。"
        extra={
          <Input.Search
            allowClear
            value={keywordInput}
            placeholder="班级名 / 老师手机号 / 昵称"
            style={{ width: 320 }}
            onChange={(event) => setKeywordInput(event.target.value)}
            onSearch={handleSearch}
          />
        }
      />
      {error ? (
        <Alert
          type="error"
          showIcon
          message="班级列表加载失败"
          description={error}
          action={<Button onClick={() => void load()}>重试</Button>}
          style={{ marginBottom: 16 }}
        />
      ) : null}
      <div className="page-card">
        <Table<AdminClass>
          rowKey="id"
          columns={columns}
          dataSource={classes}
          loading={loading}
          scroll={{ x: 1000 }}
          pagination={{
            current: pageNum,
            pageSize: PAGE_SIZE,
            total,
            showSizeChanger: false,
            showTotal: (count) => `共 ${count} 个班级`,
            onChange: (page) => setPageNum(page),
          }}
          locale={{ emptyText: '没有匹配的班级' }}
        />
      </div>
      <Modal
        title="修改班级名称"
        open={Boolean(renaming)}
        onOk={() => void handleRename()}
        onCancel={() => setRenaming(null)}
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
