/**
 * Web 预览图片选择：浏览器文件输入，兼容上传通道的 Blob 描述。
 */
import type { ImagePickResult, ImagePickSource, PickedImage } from './imagePicker.native';

export type { ImagePickResult, ImagePickSource, PickedImage };

function pickWithInput(): Promise<PickedImage | null> {
  return new Promise((resolve) => {
    if (typeof document === 'undefined') {
      resolve(null);
      return;
    }
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/jpeg,image/png';
    input.onchange = () => {
      const file = input.files?.[0];
      if (!file) {
        resolve(null);
        return;
      }
      resolve({
        uri: URL.createObjectURL(file),
        name: file.name || `writing-${Date.now()}.jpg`,
        mimeType: file.type || 'image/jpeg',
      });
    };
    input.click();
  });
}

export async function pickImage(source: ImagePickSource): Promise<ImagePickResult> {
  if (source === 'camera') {
    return { image: null, error: 'Web 预览暂不支持拍照，请使用相册选择' };
  }
  const image = await pickWithInput();
  return { image };
}
