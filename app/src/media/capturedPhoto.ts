/**
 * 相机页与书写页之间的一次性照片交接。
 *
 * <p>相机页拍完返回时无法用 {@code router.setParams} 把参数传给上一页
 * （setParams 只更新当前路由），这里用模块级的一次性缓存传递：
 * 相机页拍完存入，书写页重新获得焦点时取走并立即上传。</p>
 */
import type { PickedImage } from './imagePicker.native';

let pendingPhoto: PickedImage | null = null;

export function stashCapturedPhoto(image: PickedImage): void {
  pendingPhoto = image;
}

/** 取走待上传照片；没有时返回 null，保证同一张照片只消费一次。 */
export function takeCapturedPhoto(): PickedImage | null {
  const image = pendingPhoto;
  pendingPhoto = null;
  return image;
}
