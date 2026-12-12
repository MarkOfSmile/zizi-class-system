import { useCallback, useEffect, useMemo, useState } from 'react';
import { PlusOutlined } from '@ant-design/icons';
import {
  Alert,
  Button,
  Card,
  Descriptions,
  Modal,
  Space,
  Table,
  Tag,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate, useParams } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import { deleteLesson } from '../../api/lessons';
import { getTextbook } from '../../api/textbooks';
import type { LessonSummary, TextbookDetail } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import { gradeLabel, semesterLabel } from '../../utils/format';

export function TextbookDetailPage() {
  const { id = '' } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [detail, setDetail] = useState<TextbookDetail | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setDetail(await getTextbook(id));
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void load();
  }, [load]);

  const groups = useMemo(() => {
    const map = new Map<string, LessonSummary[]>();
    detail?.lessons.forEach((lesson) => {
      const list = map.get(lesson.unitName) ?? [];
      list.push(lesson);
      map.set(lesson.unitName, list);
    });
    return [...map.entries()];
  }, [detail]);

  const handleDeleteLesson = (lesson: LessonSummary) => {
    Modal.confirm({
      title: '删除课文',
      content: `确定删除「${lesson.title}」？课文句子会一并删除。`,
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await deleteLesson(lesson.id);
          message.success('课文已删除');
          await load();
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  const columns: ColumnsType<LessonSummary> = [
    { title: '课文标题', dataIndex: 'title' },
    { title: '句数', dataIndex: 'sentenceCount', width: 80 },
    {
      title: '示范音频',
      dataIndex: 'audioReady',
      width: 110,
      render: (ready: boolean) =>
        ready ? <Tag color="green">已就绪</Tag> : <Tag>未就绪</Tag>,
    },
    {
      title: '操作',
      width: 240,
      render: (_, row) => (
        <Space>
          <Button type="link" onClick={() => navigate(`/lessons/${row.id}`)}>
            编辑
          </Button>
          <Button type="link" onClick={() => navigate(`/lessons/${row.id}/audio`)}>
            音频
          </Button>
          <Button type="link" danger onClick={() => handleDeleteLesson(row)}>
            删除
          </Button>
        </Space>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title={detail?.name ?? '课本详情'}
        description="按单元查看课文，维护内容与示范音频。"
        onBack={() => navigate('/textbooks')}
        extra={
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => navigate(`/textbooks/${id}/lessons/new`)}
          >
            新建课文
          </Button>
        }
      />
      {error ? (
        <Alert
          type="error"
          showIcon
          message="课本详情加载失败"
          description={error}
          action={<Button onClick={() => void load()}>重试</Button>}
          style={{ marginBottom: 16 }}
        />
      ) : null}
      <Card loading={loading} style={{ marginBottom: 16 }}>
        {detail ? (
          <Descriptions column={4} size="small">
            <Descriptions.Item label="年级">{gradeLabel(detail.grade)}</Descriptions.Item>
            <Descriptions.Item label="册次">{semesterLabel(detail.semester)}</Descriptions.Item>
            <Descriptions.Item label="单元数">{detail.unitCount}</Descriptions.Item>
            <Descriptions.Item label="课文数">{detail.lessonCount}</Descriptions.Item>
          </Descriptions>
        ) : null}
      </Card>
      {groups.length === 0 && !loading ? (
        <Alert type="info" showIcon message="该课本还没有课文，点击右上角新建。" />
      ) : null}
      {groups.map(([unitName, lessons]) => (
        <Card
          key={unitName}
          className="unit-section"
          title={unitName}
          style={{ marginBottom: 16 }}
        >
          <Table<LessonSummary>
            rowKey="id"
            columns={columns}
            dataSource={lessons}
            pagination={false}
            size="middle"
          />
        </Card>
      ))}
    </>
  );
}
