/**
 * Web 预览图片选择：浏览器文件输入，兼容上传通道的 Blob 描述。
 */
import type { ImagePickResult, ImagePickSource, PickedImage } from './imagePicker.native';

export type { ImagePickResult, ImagePickSource, PickedImage };

function pickWithInput(limit: number): Promise<PickedImage[]> {
  return new Promise((resolve) => {
    if (typeof document === 'undefined') {
      resolve([]);
      return;
    }
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/jpeg,image/png';
    input.multiple = limit > 1;
    input.onchange = () => {
      const files = Array.from(input.files ?? []).slice(0, limit);
      if (files.length === 0) {
        resolve([]);
        return;
      }
      resolve(files.map((file, index) => ({
        uri: URL.createObjectURL(file),
        name: file.name || `photo-${Date.now()}-${index + 1}.jpg`,
        mimeType: file.type || 'image/jpeg',
      })));
    };
    input.oncancel = () => resolve([]);
    input.click();
  });
}

export async function pickImages(source: ImagePickSource, limit = 1): Promise<ImagePickResult> {
  if (source === 'camera') {
    return { images: [], error: 'Web 预览暂不支持拍照，请使用相册选择' };
  }
  const max = Math.max(1, Math.floor(limit));
  const images = await pickWithInput(max);
  return { images };
}
