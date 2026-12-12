import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { login } from '../../api/auth';
import { ApiError } from '../../api/client';
import { SessionProvider } from '../../auth/SessionContext';
import { LoginPage } from './LoginPage';

vi.mock('../../api/auth', () => ({
  login: vi.fn(),
  me: vi.fn(),
}));

const loginMock = vi.mocked(login);

function renderLogin() {
  return render(
    <SessionProvider>
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/textbooks" element={<div>textbooks-page</div>} />
        </Routes>
      </MemoryRouter>
    </SessionProvider>,
  );
}

function fillAndSubmit() {
  fireEvent.change(screen.getByPlaceholderText('请输入管理端账号'), {
    target: { value: 'admin' },
  });
  fireEvent.change(screen.getByPlaceholderText('请输入密码'), {
    target: { value: 'secret' },
  });
  fireEvent.click(screen.getByRole('button', { name: /登\s*录/ }));
}

describe('LoginPage', () => {
  beforeEach(() => {
    window.localStorage.clear();
    loginMock.mockReset();
  });

  it('logs in and navigates to textbooks', async () => {
    loginMock.mockResolvedValue({ token: 'token-1', expiresIn: 3600, username: 'admin' });
    renderLogin();

    fillAndSubmit();

    expect(await screen.findByText('textbooks-page')).toBeInTheDocument();
    expect(loginMock).toHaveBeenCalledWith('admin', 'secret');
  });

  it('shows backend message on failure and stays on login', async () => {
    loginMock.mockRejectedValue(new ApiError('11005', '账号或密码错误'));
    renderLogin();

    fillAndSubmit();

    expect(await screen.findByText('账号或密码错误')).toBeInTheDocument();
    expect(screen.queryByText('textbooks-page')).not.toBeInTheDocument();
  });
});
