/**
 * 老师班级列表页：从「我的」或作业空态进入的独立页面。
 */
import { useRouter } from 'expo-router';
import React from 'react';
import { TeacherClassesView } from '../../../components/teacher/TeacherClassesView';

export default function TeacherClassesScreen() {
  const router = useRouter();
  return <TeacherClassesView onBack={() => router.back()} />;
}
