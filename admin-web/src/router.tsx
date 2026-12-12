import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { RequireAuth } from './auth/RequireAuth';
import { AdminLayout } from './layout/AdminLayout';
import { ClassDetailPage } from './pages/classes/ClassDetailPage';
import { ClassesPage } from './pages/classes/ClassesPage';
import { LessonAudioPage } from './pages/lessons/LessonAudioPage';
import { LessonEditPage } from './pages/lessons/LessonEditPage';
import { LoginPage } from './pages/login/LoginPage';
import { TextbookDetailPage } from './pages/textbooks/TextbookDetailPage';
import { TextbookListPage } from './pages/textbooks/TextbookListPage';
import { UsersPage } from './pages/users/UsersPage';

export function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route element={<RequireAuth />}>
          <Route element={<AdminLayout />}>
            <Route path="/" element={<Navigate to="/textbooks" replace />} />
            <Route path="/textbooks" element={<TextbookListPage />} />
            <Route path="/textbooks/:id" element={<TextbookDetailPage />} />
            <Route
              path="/textbooks/:textbookId/lessons/new"
              element={<LessonEditPage mode="create" />}
            />
            <Route path="/lessons/:id" element={<LessonEditPage mode="edit" />} />
            <Route path="/lessons/:id/audio" element={<LessonAudioPage />} />
            <Route path="/users" element={<UsersPage />} />
            <Route path="/classes" element={<ClassesPage />} />
            <Route path="/classes/:id" element={<ClassDetailPage />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/textbooks" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
