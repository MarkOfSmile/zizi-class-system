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
  image: PickedImage | null;
  permissionDenied?: boolean;
  error?: string;
}

function toPicked(asset: ImagePicker.ImagePickerAsset): PickedImage {
  const extension = asset.uri.toLowerCase().match(/\.([a-z0-9]+)(?:\?|$)/)?.[1];
  const safeExtension = extension && ['jpg', 'jpeg', 'png'].includes(extension) ? extension : 'jpg';
  return {
    uri: asset.uri,
    name: asset.fileName || `writing-${Date.now()}.${safeExtension}`,
    mimeType: asset.mimeType || (safeExtension === 'png' ? 'image/png' : 'image/jpeg'),
  };
}

export async function pickImage(source: ImagePickSource): Promise<ImagePickResult> {
  try {
    const permission = source === 'camera'
      ? await ImagePicker.requestCameraPermissionsAsync()
      : await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!permission.granted) {
      return { image: null, permissionDenied: true };
    }
    const result = source === 'camera'
      ? await ImagePicker.launchCameraAsync({
          mediaTypes: ['images'],
          quality: 0.8,
          allowsEditing: false,
        })
      : await ImagePicker.launchImageLibraryAsync({
          mediaTypes: ['images'],
          quality: 0.8,
          allowsEditing: false,
        });
    if (result.canceled || !result.assets?.length) {
      return { image: null };
    }
    return { image: toPicked(result.assets[0]) };
  } catch {
    return { image: null, error: '图片选择失败，请重试' };
  }
}
