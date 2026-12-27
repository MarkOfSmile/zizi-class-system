/**
 * 存储直链与客户端直传。
 *
 * <p>示范音频、书写照片由服务器签发带时效的直链：读取直接请求存储，上传先向业务接口
 * 申请登记凭证，再按预签名地址 PUT，最后向业务接口登记。直链与凭证都不写入本地持久存储。</p>
 */
import { File } from 'expo-file-system';
import {
  ImageManipulator,
  SaveFormat,
  type ImageManipulatorContext,
  type ImageRef,
} from 'expo-image-manipulator';
import { Platform } from 'react-native';
import { ApiError, API_BASE } from './client';

export type { AudioLink, SignedLink, UploadGrant } from './types';

/** 直传默认超时：音频较大，比普通请求（30s）放宽。 */
export const UPLOAD_TIMEOUT_MS = 120_000;

/** 本地文件读取失败的错误码；与网络失败（-1）区分，避免误报网络异常。 */
const LOCAL_FILE_ERROR_CODE = '-3';

/** 书写照片上传前压缩的长边像素与 JPEG 质量。 */
export const PHOTO_MAX_EDGE = 1600;
export const PHOTO_JPEG_QUALITY = 0.8;

export interface UploadImageInput {
  uri: string;
  name: string;
  mimeType: string;
}

export interface PreparedImage extends UploadImageInput {
  /** 压缩后文件的字节数；申请登记凭证时提交 */
  size: number;
}

/** 签名直链可能是相对地址（本地磁盘模式），按 API_BASE 补全；绝对地址原样返回。 */
export function resolveStorageUrl(url: string): string {
  return url.startsWith('/') ? `${API_BASE}${url}` : url;
}

/** 读取本地文件字节数；Web 预览从 blob URL 取。 */
export async function resolveLocalFileSize(uri: string): Promise<number> {
  if (Platform.OS === 'web') {
    const response = await fetch(uri);
    if (!response.ok) {
      throw new ApiError(LOCAL_FILE_ERROR_CODE, '读取文件失败，请重试');
    }
    return (await response.blob()).size;
  }
  const size = new File(uri).size;
  if (!Number.isFinite(size) || size <= 0) {
    throw new ApiError(LOCAL_FILE_ERROR_CODE, '读取文件失败，请重试');
  }
  return size;
}

function jpegFileName(name: string): string {
  const trimmed = name.trim();
  const withoutExtension = trimmed.replace(/\.[^./\\]+$/, '');
  return `${withoutExtension || `photo-${Date.now()}`}.jpg`;
}

/**
 * 书写照片上传前统一压缩：长边不超过 1600 像素、JPEG 质量 0.8。
 *
 * <p>压缩失败时退回原图，由后端继续按大小与格式校验。</p>
 */
export async function compressImageForUpload(image: UploadImageInput): Promise<PreparedImage> {
  let context: ImageManipulatorContext | undefined;
  let rendered: ImageRef | undefined;
  try {
    context = ImageManipulator.manipulate(image.uri, {
      maxWidth: PHOTO_MAX_EDGE,
      maxHeight: PHOTO_MAX_EDGE,
    });
    rendered = await context.renderAsync();
    const result = await rendered.saveAsync({
      compress: PHOTO_JPEG_QUALITY,
      format: SaveFormat.JPEG,
    });
    return {
      uri: result.uri,
      name: jpegFileName(image.name),
      mimeType: 'image/jpeg',
      size: await resolveLocalFileSize(result.uri),
    };
  } catch {
    return {
      ...image,
      size: await resolveLocalFileSize(image.uri),
    };
  } finally {
    rendered?.release();
    context?.release();
  }
}

interface NativeFileBody {
  uri: string;
  type: string;
  name: string;
}

function parseErrorPayload(text: string): { code?: string; message?: string } {
  if (!text) {
    return {};
  }
  try {
    const parsed = JSON.parse(text) as { code?: unknown; message?: unknown };
    return {
      code: typeof parsed.code === 'string' ? parsed.code : undefined,
      message: typeof parsed.message === 'string' ? parsed.message : undefined,
    };
  } catch {
    return {};
  }
}

async function sendUploadBody(
  xhr: XMLHttpRequest,
  fileUri: string,
  contentType: string,
): Promise<void> {
  if (Platform.OS === 'web') {
    const response = await fetch(fileUri);
    if (!response.ok) {
      throw new ApiError(LOCAL_FILE_ERROR_CODE, '读取文件失败，请重试');
    }
    xhr.send(await response.blob());
    return;
  }
  const body: NativeFileBody = {
    uri: fileUri,
    type: contentType,
    name: fileUri.slice(fileUri.lastIndexOf('/') + 1) || 'upload',
  };
  xhr.send(body as unknown as XMLHttpRequestBodyInit);
}

/**
 * 按预签名地址 PUT 本地文件。
 *
 * <p>直传地址自带签名，不附带登录令牌；非 2xx 一律抛 {@link ApiError}。
 * onProgress 为 0~100 百分比。</p>
 */
export function putToPresignedUrl(
  url: string,
  fileUri: string,
  contentType: string,
  onProgress?: (percent: number) => void,
): Promise<void> {
  return new Promise<void>((resolve, reject) => {
    let settled = false;
    const settle = (action: () => void) => {
      if (settled) {
        return;
      }
      settled = true;
      action();
    };

    const xhr = new XMLHttpRequest();
    xhr.open('PUT', resolveStorageUrl(url), true);
    xhr.timeout = UPLOAD_TIMEOUT_MS;
    xhr.setRequestHeader('Content-Type', contentType);

    if (xhr.upload) {
      xhr.upload.onprogress = (event) => {
        if (!onProgress) {
          return;
        }
        const total = event.lengthComputable && event.total > 0 ? event.total : 0;
        if (total === 0) {
          return;
        }
        const percent = Math.round((event.loaded / total) * 100);
        onProgress(Math.max(0, Math.min(100, percent)));
      };
    }

    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        onProgress?.(100);
        settle(resolve);
        return;
      }
      const payload = parseErrorPayload(xhr.responseText);
      settle(() => reject(new ApiError(
        payload.code ?? String(xhr.status),
        payload.message || `上传失败（${xhr.status}）`,
        xhr.status,
      )));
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

    void sendUploadBody(xhr, fileUri, contentType).catch((error: unknown) => {
      const failure = error instanceof ApiError
        ? error
        : new ApiError(LOCAL_FILE_ERROR_CODE, '读取文件失败，请重试');
      settle(() => reject(failure));
    });
  });
}

/**
 * 把远程文件下载到指定本地路径，覆盖已有文件；onProgress 为 0~100 百分比。
 *
 * <p>失败时可能留下半截文件（Android），由调用方按 destUri 清理。</p>
 */
export async function downloadToFile(
  url: string,
  destUri: string,
  onProgress?: (percent: number) => void,
): Promise<{ uri: string; size: number }> {
  const destination = new File(destUri);
  if (destination.exists) {
    destination.delete();
  }
  const file = await File.downloadFileAsync(resolveStorageUrl(url), destination, {
    idempotent: true,
    onProgress: ({ bytesWritten, totalBytes }) => {
      if (!onProgress || totalBytes <= 0) {
        return;
      }
      onProgress(Math.max(0, Math.min(100, Math.round((bytesWritten / totalBytes) * 100))));
    },
  });
  return { uri: file.uri, size: file.size };
}
