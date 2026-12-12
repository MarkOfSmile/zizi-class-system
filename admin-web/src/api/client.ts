import { clearSession, loadSession } from '../auth/session';
import type { ResponseResult } from './types';

const REQUEST_TIMEOUT_MS = 30000;

export class ApiError extends Error {
  readonly code: string;

  constructor(code: string, message: string) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
  }
}

let unauthorizedHandler: (() => void) | null = null;

export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

export function notifyUnauthorized(): void {
  clearSession();
  unauthorizedHandler?.();
}

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message;
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return '操作失败，请稍后重试';
}

function authHeaders(): Record<string, string> {
  const session = loadSession();
  return session ? { Authorization: `Bearer ${session.token}` } : {};
}

async function parseResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    throw new ApiError(String(response.status), `请求失败（${response.status}）`);
  }
  let body: ResponseResult<T>;
  try {
    body = (await response.json()) as ResponseResult<T>;
  } catch {
    throw new ApiError('300', '响应内容解析失败');
  }
  if (body.code === '302' || body.code === '303') {
    notifyUnauthorized();
    throw new ApiError(body.code, body.message || '登录已失效，请重新登录');
  }
  if (body.code !== '200') {
    throw new ApiError(body.code, body.message || '请求失败');
  }
  return body.data;
}

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    const response = await fetch(path, {
      ...init,
      headers: {
        ...authHeaders(),
        ...(init?.headers ?? {}),
      },
      signal: controller.signal,
    });
    return await parseResponse<T>(response);
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw new ApiError('-1', '请求超时，请稍后重试');
    }
    if (error instanceof ApiError) {
      throw error;
    }
    throw new ApiError('-1', '网络异常，请检查网络后重试');
  } finally {
    window.clearTimeout(timer);
  }
}

export async function requestPage<T>(path: string): Promise<{ records: T[]; pageParam: ResponseResult<T[]>['pageParam'] }> {
  const body = await requestRaw<T[]>(path);
  return { records: body.data, pageParam: body.pageParam };
}

async function requestRaw<T>(path: string): Promise<ResponseResult<T>> {
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    const response = await fetch(path, {
      headers: authHeaders(),
      signal: controller.signal,
    });
    if (!response.ok) {
      throw new ApiError(String(response.status), `请求失败（${response.status}）`);
    }
    const body = (await response.json()) as ResponseResult<T>;
    if (body.code === '302' || body.code === '303') {
      notifyUnauthorized();
      throw new ApiError(body.code, body.message || '登录已失效，请重新登录');
    }
    if (body.code !== '200') {
      throw new ApiError(body.code, body.message || '请求失败');
    }
    return body;
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw new ApiError('-1', '请求超时，请稍后重试');
    }
    if (error instanceof ApiError) {
      throw error;
    }
    throw new ApiError('-1', '网络异常，请检查网络后重试');
  } finally {
    window.clearTimeout(timer);
  }
}

export async function requestBlob(path: string): Promise<Blob> {
  const response = await fetch(path, { headers: authHeaders() });
  const contentType = response.headers.get('content-type') ?? '';
  if (contentType.includes('application/json')) {
    const body = (await response.json()) as ResponseResult<unknown>;
    if (body.code === '302' || body.code === '303') {
      notifyUnauthorized();
    }
    throw new ApiError(body.code, body.message || '文件读取失败');
  }
  if (!response.ok) {
    throw new ApiError(String(response.status), `文件读取失败（${response.status}）`);
  }
  return response.blob();
}

export function queryString(params: Record<string, string | number | undefined | null>): string {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value));
    }
  });
  const text = search.toString();
  return text ? `?${text}` : '';
}
