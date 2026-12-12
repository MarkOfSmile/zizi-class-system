import { useCallback, useEffect, useState } from 'react';
import { DeleteOutlined, SaveOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Form, Input, Modal, Space, Spin, Typography, message } from 'antd';
import { useNavigate, useParams } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import { createLesson, deleteLesson, getLesson, updateLesson } from '../../api/lessons';
import type { AdminLesson } from '../../api/types';
import { PageHeader } from '../../components/PageHeader';
import {
  createLessonDraftFromDetail,
  toSaveLessonRequest,
  useLessonDraft,
  validateLessonDraft,
} from '../../utils/lessonDraft';

interface LessonEditPageProps {
  mode: 'create' | 'edit';
}

export function LessonEditPage({ mode }: LessonEditPageProps) {
  const params = useParams<{ id?: string; textbookId?: string }>();
  const navigate = useNavigate();
  const [lesson, setLesson] = useState<AdminLesson | null>(null);
  const [loading, setLoading] = useState(mode === 'edit');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const {
    draft,
    reset,
    setUnitName,
    setTitle,
    setContent,
    mergeAt,
    splitAt,
    setSentenceText,
    regenerate,
  } = useLessonDraft();

  const textbookId = mode === 'create' ? (params.textbookId ?? '') : (lesson?.textbookId ?? '');

  const load = useCallback(async () => {
    if (mode !== 'edit' || !params.id) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const detail = await getLesson(params.id);
      setLesson(detail);
      reset(createLessonDraftFromDetail(detail));
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      setLoading(false);
    }
  }, [mode, params.id, reset]);

  useEffect(() => {
    void load();
  }, [load]);

  const goBack = () => {
    if (textbookId) {
      navigate(`/textbooks/${textbookId}`);
    } else {
      navigate('/textbooks');
    }
  };

  const handleSave = async () => {
    const validation = validateLessonDraft(draft);
    if (validation) {
      message.warning(validation);
      return;
    }
    setSaving(true);
    try {
      const body = toSaveLessonRequest(draft);
      if (mode === 'create') {
        await createLesson(textbookId, body);
        message.success('课文已创建');
        navigate(`/textbooks/${textbookId}`);
      } else if (params.id) {
        const updated = await updateLesson(params.id, body);
        setLesson(updated);
        reset(createLessonDraftFromDetail(updated));
        message.success('课文已保存');
      }
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = () => {
    if (mode !== 'edit' || !params.id) {
      return;
    }
    const targetTextbookId = lesson?.textbookId;
    if (!targetTextbookId) {
      return;
    }
    Modal.confirm({
      title: '删除课文',
      content: `确定删除「${lesson?.title ?? '当前课文'}」？课文句子会一并删除。`,
      okText: '删除',
      okButtonProps: { danger: true },
      cancelText: '取消',
      onOk: async () => {
        try {
          await deleteLesson(params.id ?? '');
          message.success('课文已删除');
          navigate(`/textbooks/${targetTextbookId}`);
        } catch (reason) {
          message.error(errorMessage(reason));
        }
      },
    });
  };

  if (loading) {
    return <Spin tip="课文加载中" />;
  }

  return (
    <>
      <PageHeader
        title={mode === 'create' ? '新建课文' : '编辑课文'}
        description="正文按句末标点自动切句；手动合并、拆分或改句后，正文变化不再覆盖句子。"
        onBack={goBack}
        extra={
          <Space>
            {mode === 'edit' ? (
              <Button danger icon={<DeleteOutlined />} onClick={handleDelete}>
                删除课文
              </Button>
            ) : null}
            <Button
              type="primary"
              icon={<SaveOutlined />}
              loading={saving}
              onClick={() => void handleSave()}
            >
              保存
            </Button>
          </Space>
        }
      />
      {error ? (
        <Alert
          type="error"
          showIcon
          message="课文加载失败"
          description={error}
          action={<Button onClick={() => void load()}>重试</Button>}
          style={{ marginBottom: 16 }}
        />
      ) : null}
      <Card style={{ marginBottom: 16 }}>
        <Form layout="vertical" requiredMark={false}>
          <Form.Item label="单元名称" required>
            <Input
              value={draft.unitName}
              onChange={(event) => setUnitName(event.target.value)}
              placeholder="例如 Unit 1"
              maxLength={50}
            />
          </Form.Item>
          <Form.Item label="课文标题" required>
            <Input
              value={draft.title}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="例如 Hello"
              maxLength={100}
            />
          </Form.Item>
          <Form.Item label="英文正文" required>
            <Input.TextArea
              value={draft.content}
              onChange={(event) => setContent(event.target.value)}
              placeholder="粘贴课文正文，自动按 . ! ? 切句"
              autoSize={{ minRows: 6, maxRows: 12 }}
            />
          </Form.Item>
        </Form>
      </Card>
      <Card
        title={`句子（${draft.sentences.length}）`}
        extra={
          <Button onClick={regenerate} disabled={!draft.content.trim()}>
            按正文重新切句
          </Button>
        }
      >
        {draft.sentences.length === 0 ? (
          <Typography.Text type="secondary">粘贴正文后会自动生成句子。</Typography.Text>
        ) : null}
        {draft.sentences.map((sentence, index) => (
          <div className="sentence-row" key={`${sentence.id ?? 'new'}-${index}`}>
            <div className="sentence-seq">{index + 1}</div>
            <div className="sentence-input">
              <Input
                value={sentence.text}
                onChange={(event) => setSentenceText(index, event.target.value)}
                maxLength={500}
                showCount
              />
            </div>
            <Space>
              <Button
                size="small"
                disabled={index >= draft.sentences.length - 1}
                onClick={() => mergeAt(index)}
              >
                合并下一句
              </Button>
              <Button
                size="small"
                disabled={sentence.text.trim().split(/\s+/).filter(Boolean).length < 2}
                onClick={() => splitAt(index)}
              >
                拆分
              </Button>
            </Space>
          </div>
        ))}
        <Typography.Text type="secondary">
          课文至少保留 1 句，单句不超过 500 字，最多 300 句。
        </Typography.Text>
      </Card>
    </>
  );
}
