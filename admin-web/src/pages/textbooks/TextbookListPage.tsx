import { useCallback, useEffect, useState } from 'react';
import { PlusOutlined } from '@ant-design/icons';
import { Alert, Button, Form, Modal, Select, Space, Table, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import {
  createTextbook,
  deleteTextbook,
  listTextbooks,
  updateTextbook,
} from '../../api/textbooks';
import type { Textbook } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import { gradeLabel, semesterLabel } from '../../utils/format';

interface TextbookFormValues {
  grade: number;
  semester: number;
}

const gradeOptions = Array.from({ length: 6 }, (_, index) => ({
  value: index + 1,
  label: gradeLabel(index + 1),
}));

const semesterOptions = [
  { value: 1, label: '上册' },
  { value: 2, label: '下册' },
];

export function TextbookListPage() {
  const navigate = useNavigate();
  const [items, setItems] = useState<Textbook[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Textbook | null>(null);
  const [saving, setSaving] = useState(false);
  const [form] = Form.useForm<TextbookFormValues>();

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setItems(await listTextbooks());
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const openCreate = () => {
    setEditing(null);
    form.setFieldsValue({ grade: 1, semester: 1 });
    setModalOpen(true);
  };

  const openEdit = (row: Textbook) => {
    setEditing(row);
    form.setFieldsValue({ grade: row.grade, semester: row.semester });
    setModalOpen(true);
  };

  const handleSubmit = async () => {
    const values = await form.validateFields();
    setSaving(true);
    try {
      if (editing) {
        await updateTextbook(editing.id, values.grade, values.semester);
        message.success('课本已更新');
      } else {
        await createTextbook(values.grade, values.semester);
        message.success('课本已创建');
      }
      setModalOpen(false);
      await load();
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = (row: Textbook) => {
    Modal.confirm({
      title: '删除课本',
      content: `确定删除「${row.name}」？该课本下的课文与句子会一并删除。`,
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await deleteTextbook(row.id);
          message.success('课本已删除');
          await load();
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  const columns: ColumnsType<Textbook> = [
    { title: '课本名称', dataIndex: 'name' },
    { title: '年级', dataIndex: 'grade', width: 100, render: (grade: number) => gradeLabel(grade) },
    {
      title: '册次',
      dataIndex: 'semester',
      width: 90,
      render: (semester: number) => semesterLabel(semester),
    },
    { title: '单元数', dataIndex: 'unitCount', width: 90 },
    { title: '课文数', dataIndex: 'lessonCount', width: 90 },
    {
      title: '操作',
      width: 220,
      render: (_, row) => (
        <Space>
          <Button type="link" onClick={() => navigate(`/textbooks/${row.id}`)}>
            查看
          </Button>
          <Button type="link" onClick={() => openEdit(row)}>
            编辑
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
        title="课本资源"
        description="维护课本、课文与示范音频。APP 现有管理页保留但不再维护。"
        extra={
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            新建课本
          </Button>
        }
      />
      {error ? (
        <Alert
          type="error"
          showIcon
          message="课本列表加载失败"
          description={error}
          action={<Button onClick={() => void load()}>重试</Button>}
          style={{ marginBottom: 16 }}
        />
      ) : null}
      <div className="page-card">
        <Table<Textbook>
          rowKey="id"
          columns={columns}
          dataSource={items}
          loading={loading}
          pagination={false}
          locale={{ emptyText: '暂无课本，点击右上角新建' }}
        />
      </div>
      <Modal
        title={editing ? '编辑课本' : '新建课本'}
        open={modalOpen}
        onOk={() => void handleSubmit()}
        onCancel={() => setModalOpen(false)}
        confirmLoading={saving}
        okText="保存"
        cancelText="取消"
        forceRender
      >
        <Form form={form} layout="vertical" requiredMark={false}>
          <Form.Item
            label="年级"
            name="grade"
            rules={[{ required: true, message: '请选择年级' }]}
          >
            <Select options={gradeOptions} placeholder="请选择年级" />
          </Form.Item>
          <Form.Item
            label="册次"
            name="semester"
            rules={[{ required: true, message: '请选择册次' }]}
          >
            <Select options={semesterOptions} placeholder="请选择册次" />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
