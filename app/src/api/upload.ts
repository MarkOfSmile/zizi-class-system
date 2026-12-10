/**
 * multipart 上传通道：XMLHttpRequest 实现，支持 Bearer、超时、进度与统一响应解包。
 *
 * <p>fetch 在 React Native 下无法上报上传进度且部分平台不支持 FormData 文件对象，
 * 因此上传统一走本模块；普通 JSON 请求仍走 {@link ./client}。</p>
 */
import {
  ApiError,
  API_BASE,
  CODE_AUTH_EXPIRED,
  CODE_AUTH_INVALID,
  CODE_SUCCESS,
  getAuthToken,
  notifyUnauthorized,
} from './client';

/** 上传默认超时：音频文件较大，比普通请求（30s）放宽。 */
export const UPLOAD_TIMEOUT_MS = 120_000;

/** React Native 文件描述（FormData 原生支持）。 */
export interface UploadFile {
  uri: string;
  name: string;
  type: string;
}

/** 可上传的文件：原生 {uri,name,type} 或 Web Blob/File。 */
export type UploadFileInput = UploadFile | Blob;

export interface UploadFileEntry {
  field: string;
  file: UploadFileInput;
  /** Web File 自带 name；原生对象使用自身的 name，此参数仅用于无名称 Blob。 */
  name?: string;
}

export interface UploadFormOptions {
  method?: 'POST' | 'PUT';
  fields?: Record<string, string | number | boolean | null | undefined>;
  files?: UploadFileEntry[];
  timeoutMs?: number;
  /** 上传进度百分比（0~100，四舍五入）。 */
  onProgress?: (percent: number) => void;
}

interface UploadPayload<T> {
  code?: string;
  message?: string;
  traceId?: string;
  data?: T;
}

function isBlob(value: UploadFileInput): value is Blob {
  return typeof Blob !== 'undefined' && value instanceof Blob;
}

function appendField(form: FormData, field: string, value: unknown, fileName?: string): void {
  // RN 的 FormData 接受 {uri,name,type}；DOM 的 FormData 接受 Blob/File。
  // 两边签名不同，这里收敛为一次受控的类型断言。
  const append = form.append.bind(form) as (
    name: string,
    value: unknown,
    fileName?: string,
  ) => void;
  append(field, value, fileName);
}

/** 把单个文件追加到表单；原生对象直接传，Blob/File 可附加文件名。 */
export function appendUploadFile(
  form: FormData,
  field: string,
  file: UploadFileInput,
  fileName?: string,
): void {
  if (isBlob(file)) {
    appendField(form, field, file, fileName ?? (file as File).name);
    return;
  }
  appendField(form, field, file, fileName);
}

function parsePayload<T>(text: string): UploadPayload<T> | null {
  if (!text) {
    return null;
  }
  try {
    return JSON.parse(text) as UploadPayload<T>;
  } catch {
    return null;
  }
}

function isAuthCode(code: string): boolean {
  return code === CODE_AUTH_EXPIRED || code === CODE_AUTH_INVALID;
}

/**
 * 上传 multipart 表单并解包统一响应。
 *
 * <p>业务失败抛 {@link ApiError}；302/303 或 HTTP 401 在携带令牌时触发全局登录失效；
 * 网络失败统一为 {@code ApiError('-1')}。</p>
 */
export function uploadForm<T>(path: string, options: UploadFormOptions = {}): Promise<T> {
  return new Promise<T>((resolve, reject) => {
    let settled = false;
    const settle = (action: () => void) => {
      if (settled) {
        return;
      }
      settled = true;
      action();
    };

    const form = new FormData();
    Object.entries(options.fields ?? {}).forEach(([key, value]) => {
      if (value === undefined || value === null) {
        return;
      }
      form.append(key, String(value));
    });
    (options.files ?? []).forEach((entry) => {
      appendUploadFile(form, entry.field, entry.file, entry.name);
    });

    const tokenUsed = getAuthToken();
    const xhr = new XMLHttpRequest();
    xhr.open(options.method ?? 'POST', API_BASE + path, true);
    xhr.timeout = options.timeoutMs ?? UPLOAD_TIMEOUT_MS;
    xhr.setRequestHeader('Accept', 'application/json');
    if (tokenUsed) {
      xhr.setRequestHeader('Authorization', `Bearer ${tokenUsed}`);
    }

    if (xhr.upload) {
      xhr.upload.onprogress = (event) => {
        if (!options.onProgress) {
          return;
        }
        const total = event.lengthComputable && event.total > 0 ? event.total : 0;
        if (total === 0) {
          return;
        }
        const percent = Math.round((event.loaded / total) * 100);
        options.onProgress(Math.max(0, Math.min(100, percent)));
      };
    }

    xhr.onload = () => {
      const status = xhr.status;
      const payload = parsePayload<T>(xhr.responseText);
      const code = payload?.code ?? String(status);
      const message = payload?.message || '上传失败，请重试';

      if (status === 401 || status === 302 || status === 303 || isAuthCode(code)) {
        if (tokenUsed) {
          notifyUnauthorized(code);
        }
        settle(() => reject(new ApiError(
          code,
          payload?.message || '登录已过期，请重新登录',
          status,
        )));
        return;
      }
      if (status < 200 || status >= 300) {
        settle(() => reject(new ApiError(code, message, status)));
        return;
      }
      if (!payload || typeof payload.code !== 'string') {
        settle(() => reject(new ApiError('-2', '服务响应异常，请稍后重试', status)));
        return;
      }
      const payloadCode = payload.code;
      if (payloadCode !== CODE_SUCCESS) {
        settle(() => reject(new ApiError(payloadCode, payload.message || message, status)));
        return;
      }
      settle(() => resolve(payload.data as T));
    };

    xhr.onerror = () => {
      settle(() => reject(new ApiError('-1', '网络连接失败，请检查网络后重试')));
    };
    xhr.ontimeout = () => {
      settle(() => reject(new ApiError('-1', '上传超时，请检查网络后重试')));
    };
    xhr.onabort = () => {
      settle(() => reject(new ApiError('-1', '上传已取消')));
    };

    try {
      xhr.send(form);
    } catch {
      settle(() => reject(new ApiError('-1', '网络连接失败，请检查网络后重试')));
    }
  });
}
