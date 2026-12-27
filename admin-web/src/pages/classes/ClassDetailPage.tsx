import { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Card,
  Descriptions,
  Form,
  Input,
  Modal,
  Select,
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
  importClassTextbooks,
  regenerateInviteCode,
  removeClassTextbook,
  renameClass,
} from '../../api/classes';
import { errorMessage } from '../../api/client';
import { listTextbooks } from '../../api/textbooks';
import type { AdminClassDetail, AdminClassMember, ClassTextbook, Textbook } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import { formatDateTime, gradeLabel, semesterLabel } from '../../utils/format';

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
  const [textbookOpen, setTextbookOpen] = useState(false);
  const [textbookSaving, setTextbookSaving] = useState(false);
  const [textbookOptions, setTextbookOptions] = useState<Textbook[]>([]);
  const [textbookOptionsLoading, setTextbookOptionsLoading] = useState(false);
  const [selectedTextbookIds, setSelectedTextbookIds] = useState<string[]>([]);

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

  const openImportTextbooks = async () => {
    setSelectedTextbookIds([]);
    setTextbookOpen(true);
    setTextbookOptionsLoading(true);
    try {
      setTextbookOptions(await listTextbooks());
    } catch (reason) {
      setTextbookOptions([]);
      message.error(errorMessage(reason));
    } finally {
      setTextbookOptionsLoading(false);
    }
  };

  const handleImportTextbooks = async () => {
    if (selectedTextbookIds.length === 0) {
      message.warning('请选择要导入的课本');
      return;
    }
    setTextbookSaving(true);
    try {
      const textbooks = await importClassTextbooks(id, selectedTextbookIds);
      setDetail((current) => (current ? { ...current, textbooks } : current));
      setTextbookOpen(false);
      message.success('课本已导入班级');
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setTextbookSaving(false);
    }
  };

  const handleRemoveTextbook = (textbook: ClassTextbook) => {
    Modal.confirm({
      title: '移除课本',
      content: `确定从班级移除「${textbook.name}」？移除后教师和学生将不再从本班看到该课本。`,
      okText: '移除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await removeClassTextbook(id, textbook.id);
          setDetail((current) => (
            current
              ? { ...current, textbooks: current.textbooks.filter((item) => item.id !== textbook.id) }
              : current
          ));
          message.success('课本已移除');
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

  const memberColumns: ColumnsType<AdminClassMember> = [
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

  const textbookColumns: ColumnsType<ClassTextbook> = [
    { title: '课本名称', dataIndex: 'name', width: 180 },
    {
      title: '年级',
      dataIndex: 'grade',
      width: 100,
      render: (grade: number) => gradeLabel(grade),
    },
    {
      title: '册次',
      dataIndex: 'semester',
      width: 90,
      render: (semester: number) => semesterLabel(semester),
    },
    { title: '单元数', dataIndex: 'unitCount', width: 90 },
    { title: '课文数', dataIndex: 'lessonCount', width: 90 },
    {
      title: '导入时间',
      dataIndex: 'importedAt',
      width: 180,
      render: (value: string | null | undefined) => formatDateTime(value),
    },
    {
      title: '操作',
      width: 100,
      render: (_, row) => (
        <Button type="link" danger onClick={() => handleRemoveTextbook(row)}>
          移除
        </Button>
      ),
    },
  ];

  if (loading) {
    return <Spin tip="班级加载中" />;
  }

  const importedIds = new Set((detail?.textbooks ?? []).map((item) => item.id));
  const availableTextbooks = textbookOptions.filter((item) => !importedIds.has(item.id));

  return (
    <>
      <PageHeader
        title={detail?.name ?? '班级详情'}
        description="查看班级教师、邀请码、班级课本与成员；支持导入课本、改名、重新生成邀请码和删除班级。"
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
      <Card
        title="班级课本"
        style={{ marginBottom: 16 }}
        extra={(
          <Button type="primary" onClick={() => void openImportTextbooks()}>
            导入课本
          </Button>
        )}
      >
        <Table<ClassTextbook>
          rowKey="id"
          columns={textbookColumns}
          dataSource={detail?.textbooks ?? []}
          pagination={false}
          size="middle"
          locale={{ emptyText: '暂未导入课本，点击右上角「导入课本」选择课本' }}
        />
      </Card>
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
          columns={memberColumns}
          dataSource={detail?.members ?? []}
          pagination={false}
          size="middle"
          locale={{ emptyText: '暂无成员' }}
        />
      </Card>
      <Modal
        title="导入课本"
        open={textbookOpen}
        onOk={() => void handleImportTextbooks()}
        onCancel={() => setTextbookOpen(false)}
        confirmLoading={textbookSaving}
        okText="导入"
        cancelText="取消"
        forceRender
      >
        <Typography.Paragraph type="secondary">
          从课本资源中选择要导入到本班级的课本，可多选；导入后教师和学生可在班级课本中查看。
        </Typography.Paragraph>
        <Select
          mode="multiple"
          style={{ width: '100%' }}
          placeholder="请选择课本"
          loading={textbookOptionsLoading}
          value={selectedTextbookIds}
          onChange={setSelectedTextbookIds}
          optionFilterProp="label"
          options={availableTextbooks.map((item) => ({
            value: item.id,
            label: `${item.name}（${gradeLabel(item.grade)}${semesterLabel(item.semester)} · ${item.unitCount} 单元 / ${item.lessonCount} 篇）`,
          }))}
          notFoundContent={textbookOptionsLoading ? '加载中…' : '没有可导入的课本'}
        />
      </Modal>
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
