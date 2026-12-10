/**
 * 笔记编辑表单：标题 + 正文。
 */
import React from 'react';
import { View } from 'react-native';
import { TextField } from '../components/base';

export interface NoteFormProps {
  title: string;
  content: string;
  onTitleChange: (value: string) => void;
  onContentChange: (value: string) => void;
  titleError?: string;
  editable?: boolean;
}

export function NoteForm({
  title,
  content,
  onTitleChange,
  onContentChange,
  titleError,
  editable = true,
}: NoteFormProps) {
  return (
    <View style={{ gap: 16 }}>
      <TextField
        label="标题"
        value={title}
        onChangeText={onTitleChange}
        placeholder="给这条笔记起个标题"
        maxLength={100}
        editable={editable}
        error={titleError}
        required
      />
      <TextField
        label="正文"
        value={content}
        onChangeText={onContentChange}
        placeholder="写点什么…"
        maxLength={5000}
        editable={editable}
        multiline
        inputStyle={{ minHeight: 180 }}
      />
    </View>
  );
}
