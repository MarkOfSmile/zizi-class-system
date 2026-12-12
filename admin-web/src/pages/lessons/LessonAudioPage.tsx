import { useCallback, useEffect, useRef, useState } from 'react';
import { PlayCircleOutlined, SaveOutlined, UploadOutlined } from '@ant-design/icons';
import {
  Alert,
  Button,
  Card,
  Descriptions,
  InputNumber,
  Modal,
  Progress,
  Space,
  Spin,
  Table,
  Tag,
  Tooltip,
  Typography,
  Upload,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate, useParams } from 'react-router-dom';
import { errorMessage } from '../../api/client';
import {
  completeAudioUpload,
  getLesson,
  requestAudioUpload,
  saveLessonTimings,
  uploadToPresignedUrl,
  type AudioUploadTicket,
} from '../../api/lessons';
import type { AdminLesson, AdminLessonAudio } from '../../api/types';
import { AudioPlayer, type AudioPlayerHandle } from '../../components/AudioPlayer';
import { PageHeader } from '../../components/PageHeader';
import {
  AUDIO_FORMAT_MESSAGE,
  audioMimeType,
  isSupportedAudioFile,
} from '../../utils/audioFile';
import {
  buildTimingRows,
  formatAudioSize,
  formatClock,
  toTimingPayload,
  validateTimingRows,
  type TimingRow,
} from '../../utils/timing';

export function LessonAudioPage() {
  const { id = '' } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const playerRef = useRef<AudioPlayerHandle>(null);
  const [lesson, setLesson] = useState<AdminLesson | null>(null);
  const [rows, setRows] = useState<TimingRow[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);
  const [progress, setProgress] = useState(0);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const detail = await getLesson(id);
      setLesson(detail);
      setRows(buildTimingRows(detail.sentences));
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void load();
  }, [load]);

  const hasAudio = Boolean(lesson?.audioFileName);
  const durationMs = lesson?.audioDurationMs ?? 0;

  const doUpload = async (file: File) => {
    setUploading(true);
    setProgress(0);
    const contentType = audioMimeType(file.name);
    try {
      let ticket: AudioUploadTicket;
      try {
        ticket = await requestAudioUpload(id, {
          fileName: file.name,
          contentType,
          size: file.size,
        });
      } catch (reason) {
        message.error(`获取上传地址失败：${errorMessage(reason)}`);
        return;
      }
      try {
        await uploadToPresignedUrl(ticket.url, file, contentType, setProgress);
      } catch (reason) {
        message.error(`音频直传失败：${errorMessage(reason)}`);
        return;
      }
      let updated: AdminLessonAudio;
      try {
        updated = await completeAudioUpload(id, ticket.uploadToken);
      } catch (reason) {
        message.error(`音频已直传，但登记失败：${errorMessage(reason)}。请重新上传音频。`);
        return;
      }
      setLesson(updated);
      setRows(buildTimingRows(updated.sentences));
      const hint = updated.estimatedCount > 0
        ? `，其中 ${updated.estimatedCount} 句按字数估算`
        : '';
      message.success(`已自动定位 ${updated.sentences.length} 句${hint}`);
    } finally {
      setUploading(false);
      setProgress(0);
    }
  };

  const handleFile = (file: File) => {
    if (uploading) {
      return;
    }
    if (!isSupportedAudioFile(file.name, file.size)) {
      message.error(AUDIO_FORMAT_MESSAGE);
      return;
    }
    if (hasAudio) {
      Modal.confirm({
        title: '替换示范音频',
        content: '替换后会自动重新定位逐句时间轴，原有时间将被更新。确定替换？',
        okText: '替换',
        cancelText: '取消',
        onOk: () => doUpload(file),
      });
      return;
    }
    void doUpload(file);
  };

  const updateTiming = (index: number, field: 'startMs' | 'endMs', value: number | null) => {
    setRows((current) => current.map((row, rowIndex) => (
      rowIndex === index ? { ...row, [field]: value } : row
    )));
  };

  const handleSave = async () => {
    if (!durationMs) {
      message.error('请先上传示范音频');
      return;
    }
    if (!validateTimingRows(rows, durationMs)) {
      message.error('请检查每句起止时间：0 ≤ 开始 < 结束 ≤ 音频时长');
      return;
    }
    setSaving(true);
    try {
      const updated = await saveLessonTimings(id, { timings: toTimingPayload(rows) });
      setLesson(updated);
      setRows(buildTimingRows(updated.sentences));
      message.success('时间轴已保存');
    } catch (reason) {
      message.error(errorMessage(reason));
    } finally {
      setSaving(false);
    }
  };

  const columns: ColumnsType<TimingRow> = [
    { title: '#', dataIndex: 'seq', width: 60 },
    {
      title: '句子',
      dataIndex: 'text',
      render: (text: string) => (
        <Typography.Text className="timing-text" ellipsis={{ tooltip: text }}>
          {text}
        </Typography.Text>
      ),
    },
    {
      title: '开始（毫秒）',
      width: 140,
      render: (_, row, index) => (
        <InputNumber
          min={0}
          max={durationMs || undefined}
          value={row.startMs}
          disabled={!hasAudio}
          onChange={(value) => updateTiming(index, 'startMs', typeof value === 'number' ? value : null)}
          style={{ width: 120 }}
        />
      ),
    },
    {
      title: '结束（毫秒）',
      width: 140,
      render: (_, row, index) => (
        <InputNumber
          min={0}
          max={durationMs || undefined}
          value={row.endMs}
          disabled={!hasAudio}
          onChange={(value) => updateTiming(index, 'endMs', typeof value === 'number' ? value : null)}
          style={{ width: 120 }}
        />
      ),
    },
    {
      title: '试听',
      width: 100,
      render: (_, row) => (
        <Button
          size="small"
          icon={<PlayCircleOutlined />}
          disabled={row.startMs === null || row.endMs === null || !hasAudio}
          onClick={() => playerRef.current?.playRange(row.startMs ?? 0, row.endMs ?? 0)}
        >
          本句
        </Button>
      ),
    },
  ];

  if (loading) {
    return <Spin tip="课文加载中" />;
  }

  return (
    <>
      <PageHeader
        title={`示范音频${lesson?.title ? ` · ${lesson.title}` : ''}`}
        description="上传或替换整篇示范音频，逐句微调起止时间并试听。"
        onBack={() => navigate(`/lessons/${id}`)}
        extra={
          <Button
            type="primary"
            icon={<SaveOutlined />}
            loading={saving}
            disabled={!hasAudio}
            onClick={() => void handleSave()}
          >
            保存时间轴
          </Button>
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
      <Card title="整篇音频" style={{ marginBottom: 16 }}>
        {hasAudio && lesson ? (
          <>
            <Descriptions column={3} size="small" style={{ marginBottom: 12 }}>
              <Descriptions.Item label="文件">
                {lesson.audioFileName}
              </Descriptions.Item>
              <Descriptions.Item label="大小">
                {formatAudioSize(lesson.audioSize)}
              </Descriptions.Item>
              <Descriptions.Item label="时长">
                {durationMs ? formatClock(durationMs) : '—'}
              </Descriptions.Item>
            </Descriptions>
            <div style={{ marginBottom: 12 }}>
              <AudioPlayer
                key={lesson.audioUploadedAt ?? lesson.id}
                ref={playerRef}
                lessonId={id}
              />
            </div>
            <Space>
              <Button icon={<PlayCircleOutlined />} onClick={() => playerRef.current?.playAll()}>
                播放整篇
              </Button>
              <Upload
                accept=".mp3,.m4a,.wav"
                showUploadList={false}
                beforeUpload={(file) => {
                  handleFile(file);
                  return false;
                }}
              >
                <Button icon={<UploadOutlined />} loading={uploading}>
                  替换音频
                </Button>
              </Upload>
            </Space>
          </>
        ) : (
          <Space direction="vertical" size={12}>
            <Alert
              type="info"
              showIcon
              message="还没有示范音频"
              description="支持 mp3、m4a、wav，单文件不超过 20MB。"
            />
            <Upload
              accept=".mp3,.m4a,.wav"
              showUploadList={false}
              beforeUpload={(file) => {
                handleFile(file);
                return false;
              }}
            >
              <Button type="primary" icon={<UploadOutlined />} loading={uploading}>
                上传音频
              </Button>
            </Upload>
          </Space>
        )}
        {uploading ? (
          <Progress
            percent={progress}
            status="active"
            format={(percent) => `${percent ?? 0}%`}
            style={{ marginTop: 12 }}
          />
        ) : null}
      </Card>
      <Card
        title="逐句时间轴"
        extra={
          hasAudio ? <Tag color={lesson?.audioReady ? 'green' : 'orange'}>
            {lesson?.audioReady ? '已就绪' : '待保存'}
          </Tag> : null
        }
      >
        {!hasAudio ? (
          <Typography.Text type="secondary">上传音频后即可调整逐句时间。</Typography.Text>
        ) : (
          <>
            <Alert
              type="info"
              showIcon
              message="时间单位为毫秒，要求 0 ≤ 开始 < 结束 ≤ 音频时长；保存后会重新判断音频是否就绪。"
              style={{ marginBottom: 12 }}
            />
            <Table<TimingRow>
              rowKey="sentenceId"
              columns={columns}
              dataSource={rows}
              pagination={false}
              size="middle"
            />
            <div style={{ marginTop: 12 }}>
              <Tooltip title="停止当前试听">
                <Button onClick={() => playerRef.current?.stop()}>停止试听</Button>
              </Tooltip>
            </div>
          </>
        )}
      </Card>
    </>
  );
}
