/**
 * 笔记详情/编辑：演示按 id 查询、更新与删除。
 */
import { useLocalSearchParams, useRouter } from 'expo-router';
import React, { useCallback, useEffect, useState } from 'react';
import { View } from 'react-native';
import { errorMessage } from '../../api/client';
import { notesApi } from '../../api/notes';
import {
  ErrorState,
  LoadingScreen,
  NavBar,
  Page,
  PrimaryButton,
} from '../../components/base';
import { NoteForm } from '../../components/NoteForm';
import { useConfirm, useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

export default function NoteDetailScreen() {
  const router = useRouter();
  const toast = useToast();
  const confirm = useConfirm();
  const { tokens } = useTheme();
  const params = useLocalSearchParams<{ id: string }>();
  const noteId = typeof params.id === 'string' ? params.id : '';
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [titleError, setTitleError] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    if (!noteId) {
      setError('笔记 id 缺失');
      setLoading(false);
      return;
    }
    setLoading(true);
    setError('');
    try {
      const note = await notesApi.detail(noteId);
      setTitle(note.title);
      setContent(note.content);
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [noteId]);

  useEffect(() => {
    void load();
  }, [load]);

  const save = async () => {
    const trimmedTitle = title.trim();
    if (!trimmedTitle) {
      setTitleError('请输入标题');
      return;
    }
    setTitleError('');
    setSaving(true);
    try {
      await notesApi.update(noteId, { title: trimmedTitle, content });
      toast('已保存');
      router.back();
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const remove = async () => {
    const confirmed = await confirm({
      title: '删除笔记',
      message: '删除后不可恢复，确定删除吗？',
      confirmText: '删除',
      danger: true,
    });
    if (!confirmed) {
      return;
    }
    try {
      await notesApi.remove(noteId);
      router.back();
    } catch (err) {
      toast(errorMessage(err));
    }
  };

  if (loading) {
    return <LoadingScreen text="正在加载笔记…" />;
  }

  if (error) {
    return (
      <Page header={<NavBar title="笔记" onBack={() => router.back()} />}>
        <ErrorState message={error} onRetry={load} />
      </Page>
    );
  }

  return (
    <Page
      header={<NavBar title="编辑笔记" onBack={() => router.back()} rightText="删除" onRight={remove} />}
      footer={
        <View style={{ marginHorizontal: tokens.spacing.page, marginBottom: tokens.spacing.gap12 }}>
          <PrimaryButton title="保存" onPress={save} loading={saving} block />
        </View>
      }
    >
      <NoteForm
        title={title}
        content={content}
        onTitleChange={(value) => {
          setTitle(value);
          if (titleError) {
            setTitleError('');
          }
        }}
        onContentChange={setContent}
        titleError={titleError}
        editable={!saving}
      />
    </Page>
  );
}
