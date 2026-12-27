/**
 * 原生图片选择/拍照：expo-image-picker，返回可上传文件描述。
 */
import * as ImagePicker from 'expo-image-picker';

export type ImagePickSource = 'camera' | 'library';

export interface PickedImage {
  uri: string;
  name: string;
  mimeType: string;
}

export interface ImagePickResult {
  images: PickedImage[];
  permissionDenied?: boolean;
  error?: string;
}

function toPicked(asset: ImagePicker.ImagePickerAsset, index: number): PickedImage {
  const extension = asset.uri.toLowerCase().match(/\.([a-z0-9]+)(?:\?|$)/)?.[1];
  const safeExtension = extension && ['jpg', 'jpeg', 'png'].includes(extension) ? extension : 'jpg';
  const fallbackName = index === 0
    ? `photo-${Date.now()}.${safeExtension}`
    : `photo-${Date.now()}-${index + 1}.${safeExtension}`;
  return {
    uri: asset.uri,
    name: asset.fileName || fallbackName,
    mimeType: asset.mimeType || (safeExtension === 'png' ? 'image/png' : 'image/jpeg'),
  };
}

/**
 * 选择图片：拍照一次返回一张；相册在 limit 大于 1 时允许一次多选，最多 limit 张。
 */
export async function pickImages(source: ImagePickSource, limit = 1): Promise<ImagePickResult> {
  try {
    const permission = source === 'camera'
      ? await ImagePicker.requestCameraPermissionsAsync()
      : await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!permission.granted) {
      return { images: [], permissionDenied: true };
    }
    const max = Math.max(1, Math.floor(limit));
    if (source === 'camera') {
      const result = await ImagePicker.launchCameraAsync({
        mediaTypes: ['images'],
        allowsEditing: false,
      });
      if (result.canceled || !result.assets?.length) {
        return { images: [] };
      }
      return { images: [toPicked(result.assets[0], 0)] };
    }
    const result = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ['images'],
      allowsEditing: false,
      allowsMultipleSelection: max > 1,
      selectionLimit: max,
      orderedSelection: max > 1,
    });
    if (result.canceled || !result.assets?.length) {
      return { images: [] };
    }
    return {
      images: result.assets.slice(0, max).map((asset, index) => toPicked(asset, index)),
    };
  } catch {
    return { images: [], error: '图片选择失败，请重试' };
  }
}
