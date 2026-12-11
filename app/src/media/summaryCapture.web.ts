/**
 * Web 预览导出：不支持相册保存，分享降级为浏览器下载。
 */
import type { ComponentRef, RefObject } from 'react';
import type { View } from 'react-native';

/** 可截图的 View 引用类型（React 19 / RN 0.88）。 */
export type ViewRef = ComponentRef<typeof View>;

export type CaptureAction = 'save' | 'share';

export interface CaptureResult {
  ok: boolean;
  permissionDenied?: boolean;
  message: string;
}

export async function saveOrShareView(
  _target: RefObject<ViewRef | null>,
  action: CaptureAction,
): Promise<CaptureResult> {
  return {
    ok: false,
    message: action === 'save' ? 'Web 预览暂不支持保存相册' : 'Web 预览暂不支持系统分享',
  };
}
