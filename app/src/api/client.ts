/**
 * class-system API 客户端：统一 Bearer 令牌、业务错误码与登录失效拦截。
 *
 * <p>后端统一返回 {@code {code, message, traceId, data, pageParam}}；成功码为字符串
 * {@code "200"}，登录失效码为 {@code "302"/"303"}。</p>
 */
import { Platform } from 'react-native';
import type { PageParam } from './types';

/** 各平台默认后端地址：Android 模拟器经 10.0.2.2 访问宿主机，iOS 模拟器与 Web 用 localhost。 */
const DEFAULT_API_BASE = Platform.select({
  android: 'http://10.0.2.2:8080',
  ios: 'http://localhost:8080',
  default: 'http://localhost:8080',
});

export const API_BASE =
  process.env.EXPO_PUBLIC_API_BASE?.replace(/\/+$/, '') || DEFAULT_API_BASE;

/** 业务成功码 */
export const CODE_SUCCESS = '200';
/** 令牌过期 */
export const CODE_AUTH_EXPIRED = '302';
/** 令牌无效 */
export const CODE_AUTH_INVALID = '303';

export class ApiError extends Error {
  readonly code: string;
  readonly httpStatus: number;

  constructor(code: string, message: string, httpStatus = 0) {
    super(message);
    this.name = 'ApiError';
    this.code = code;
    this.httpStatus = httpStatus;
  }
}

let authToken: string | null = null;
let unauthorizedHandler: ((code: string) => void) | null = null;

export function setAuthToken(token: string | null): void {
  authToken = token;
}

export function getAuthToken(): string | null {
  return authToken;
}

export function setUnauthorizedHandler(handler: ((code: string) => void) | null): void {
  unauthorizedHandler = handler;
}

/** 触发全局登录失效处理；供 XMLHttpRequest 上传等非 fetch 通道复用。 */
export function notifyUnauthorized(code: string): void {
  unauthorizedHandler?.(code);
}

export type QueryValue = string | number | boolean | undefined | null;

function buildUrl(path: string, query?: Record<string, QueryValue>): string {
  if (!query) {
    return API_BASE + path;
  }
  const parts: string[] = [];
  Object.entries(query).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') {
      return;
    }
    parts.push(`${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`);
  });
  return parts.length === 0 ? API_BASE + path : `${API_BASE}${path}?${parts.join('&')}`;
}

/** 默认请求超时：网络不可用时 fetch 可能永不 settle，必须主动中止。 */
export const REQUEST_TIMEOUT_MS = 30_000;

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  query?: Record<string, QueryValue>;
  timeoutMs?: number;
}

interface ResponsePayload<T> {
  code?: string;
  message?: string;
  traceId?: string;
  data?: T;
  pageParam?: PageParam;
}

export interface PageResult<T> {
  records: T[];
  pageParam: PageParam;
}

async function requestPayload<T>(path: string, options: RequestOptions = {}): Promise<ResponsePayload<T>> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  /** 本次请求实际携带的令牌：未携带时 401 只代表请求本身未鉴权，不代表会话失效。 */
  const tokenUsed = authToken;
  if (tokenUsed) {
    headers.Authorization = `Bearer ${tokenUsed}`;
  }
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const controller = new AbortController();
  const timer = setTimeout(
    () => controller.abort(),
    options.timeoutMs ?? REQUEST_TIMEOUT_MS,
  );
  let response: Response;
  let text: string;
  try {
    response = await fetch(buildUrl(path, options.query), {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      signal: controller.signal,
    });
    text = await response.text();
  } catch {
    throw new ApiError('-1', '网络连接失败，请检查网络后重试');
  } finally {
    clearTimeout(timer);
  }
  let payload: ResponsePayload<T> | null = null;
  if (text) {
    try {
      payload = JSON.parse(text) as ResponsePayload<T>;
    } catch {
      payload = null;
    }
  }
  if (response.status === 401) {
    const code = payload?.code ?? CODE_AUTH_INVALID;
    if (tokenUsed && unauthorizedHandler) {
      unauthorizedHandler(code);
    }
    throw new ApiError(code, payload?.message || '登录已过期，请重新登录', response.status);
  }
  if (!response.ok) {
    throw new ApiError(payload?.code ?? String(response.status),
      payload?.message || `请求失败（${response.status}）`, response.status);
  }
  if (!payload || typeof payload.code !== 'string') {
    throw new ApiError('-2', '服务响应异常，请稍后重试', response.status);
  }
  if (payload.code === CODE_AUTH_EXPIRED || payload.code === CODE_AUTH_INVALID) {
    if (tokenUsed && unauthorizedHandler) {
      unauthorizedHandler(payload.code);
    }
    throw new ApiError(payload.code, payload.message || '登录已过期，请重新登录', response.status);
  }
  if (payload.code !== CODE_SUCCESS) {
    throw new ApiError(payload.code, payload.message || '操作失败，请重试', response.status);
  }
  return payload;
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const payload = await requestPayload<T>(path, options);
  return payload.data as T;
}

export async function requestPage<T>(path: string, options: RequestOptions = {}): Promise<PageResult<T>> {
  const payload = await requestPayload<T[]>(path, options);
  const raw = payload.pageParam;
  // 后端 Long 统一字符串化，分页元数据在运行时是字符串；统一转回数字，避免 pageNumber + 1 拼接。
  const pageParam = {
    pageNumber: Number(raw?.pageNumber ?? 1) || 1,
    pageSize: Number(raw?.pageSize ?? 0) || 0,
    total: Number(raw?.total ?? 0) || 0,
    totalPage: Number(raw?.totalPage ?? 0) || 0,
  };
  return {
    records: payload.data ?? [],
    pageParam,
  };
}

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.code === '-1') {
      return '网络异常，请检查网络后重试';
    }
    return error.message;
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return '操作失败，请重试';
}
