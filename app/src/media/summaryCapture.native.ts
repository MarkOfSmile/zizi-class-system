/**
 * 视图截图与导出：react-native-view-shot 截图，相册保存或系统分享。
 */
import * as MediaLibrary from 'expo-media-library';
import * as Sharing from 'expo-sharing';
import type { ComponentRef, RefObject } from 'react';
import type { View } from 'react-native';
import { captureRef } from 'react-native-view-shot';

/** 可截图的 View 引用类型（React 19 / RN 0.88）。 */
export type ViewRef = ComponentRef<typeof View>;

export type CaptureAction = 'save' | 'share';

export interface CaptureResult {
  ok: boolean;
  permissionDenied?: boolean;
  message: string;
}

async function capture(target: RefObject<ViewRef | null>): Promise<string> {
  if (!target.current) {
    throw new Error('视图尚未渲染');
  }
  return captureRef(target, { format: 'png', quality: 1, result: 'tmpfile' });
}

export async function saveOrShareView(
  target: RefObject<ViewRef | null>,
  action: CaptureAction,
): Promise<CaptureResult> {
  try {
    const uri = await capture(target);
    if (action === 'share') {
      const available = await Sharing.isAvailableAsync();
      if (!available) {
        return { ok: false, message: '当前设备不支持系统分享' };
      }
      await Sharing.shareAsync(uri, {
        mimeType: 'image/png',
        dialogTitle: '分享周汇总',
        UTI: 'public.png',
      });
      return { ok: true, message: '已打开分享面板' };
    }
    const permission = await MediaLibrary.requestPermissionsAsync(true);
    if (!permission.granted) {
      return { ok: false, permissionDenied: true, message: '需要相册权限才能保存图片' };
    }
    await MediaLibrary.Asset.create(uri);
    return { ok: true, message: '已保存到相册' };
  } catch {
    return { ok: false, message: action === 'save' ? '保存失败，请重试' : '分享失败，请重试' };
  }
}
