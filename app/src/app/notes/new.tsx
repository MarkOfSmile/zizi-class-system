/**
 * 新建笔记：演示表单提交与统一错误处理。
 */
import { useRouter } from 'expo-router';
import React, { useState } from 'react';
import { errorMessage } from '../../api/client';
import { notesApi } from '../../api/notes';
import { NavBar, Page, PrimaryButton } from '../../components/base';
import { NoteForm } from '../../components/NoteForm';
import { useToast } from '../../ui/feedback';
import { useTheme } from '../../ui/theme';

export default function NewNoteScreen() {
  const router = useRouter();
  const toast = useToast();
  const { tokens } = useTheme();
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [titleError, setTitleError] = useState('');
  const [saving, setSaving] = useState(false);

  const save = async () => {
    const trimmedTitle = title.trim();
    if (!trimmedTitle) {
      setTitleError('请输入标题');
      return;
    }
    setTitleError('');
    setSaving(true);
    try {
      await notesApi.create({ title: trimmedTitle, content });
      router.back();
    } catch (err) {
      toast(errorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Page
      header={<NavBar title="新建笔记" onBack={() => router.back()} />}
      footer={
        <PrimaryButton
          title="保存"
          onPress={save}
          loading={saving}
          block
          style={{ marginHorizontal: tokens.spacing.page, marginBottom: tokens.spacing.gap12 }}
        />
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
