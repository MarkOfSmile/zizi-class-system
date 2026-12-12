/**
 * 写任务拍照页：expo-camera 自绘取景，拍完直接回书写页上传。
 *
 * <p>独立成页替代 expo-image-picker 的系统相机弹层——后者在 iOS 27 真机上
 * present 时机有黑屏问题。照片只写入 App 缓存目录，不保存到系统相册；
 * 拍完把 {uri, name, mimeType} 暂存到一次性交接区，返回 writing 页后立即上传。</p>
 */
import { useRouter } from 'expo-router';
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, AppState, Linking, Pressable, StyleSheet, Text, View } from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import { NavBar, Page } from '../../../components/base';
import { stashCapturedPhoto } from '../../../media/capturedPhoto';
import { useTheme } from '../../../ui/theme';

interface CameraPermissionState {
  granted: boolean;
  canAskAgain: boolean;
  status: string;
}

export default function HomeworkCameraScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [, requestPermission, getPermission] = useCameraPermissions({ get: false });
  const [permission, setPermission] = useState<CameraPermissionState | null>(null);
  const [permissionLoading, setPermissionLoading] = useState(true);
  const [permissionError, setPermissionError] = useState('');
  const cameraRef = useRef<CameraView>(null);
  const permissionBusyRef = useRef(false);
  const [facing, setFacing] = useState<'front' | 'back'>('back');
  const [shooting, setShooting] = useState(false);
  const [error, setError] = useState('');
  const [cameraReady, setCameraReady] = useState(false);
  const [cameraKey, setCameraKey] = useState(0);
  const [mountError, setMountError] = useState('');

  /**
   * 读取相机权限；allowRequest 为 true 且系统尚未询问过时，主动弹出授权框。
   * iOS 只有第一次请求会弹窗，之后被拒绝必须引导用户去系统设置。
   */
  const refreshPermission = useCallback(
    async (allowRequest: boolean, showLoading = true) => {
      if (permissionBusyRef.current) {
        return;
      }
      permissionBusyRef.current = true;
      try {
        const current = await getPermission();
        if (showLoading) {
          setPermissionLoading(true);
        }
        setPermissionError('');
        setPermission(current);
        if (!current.granted && allowRequest && current.canAskAgain) {
          setPermission(await requestPermission());
        }
      } catch (permissionFailure) {
        console.warn('[camera] 获取相机权限失败', permissionFailure);
        setPermissionError('无法获取相机权限，请到系统设置中检查相机权限');
      } finally {
        permissionBusyRef.current = false;
        setPermissionLoading(false);
      }
    },
    [getPermission, requestPermission],
  );

  // 进入拍照页立即请求权限，避免用户只看到空白取景框却不知道要先授权。
  useEffect(() => {
    const timer = setTimeout(() => {
      void refreshPermission(true);
    }, 0);
    return () => clearTimeout(timer);
  }, [refreshPermission]);

  // 从系统设置返回后重新读取权限，用户开启相机权限即可直接进入取景。
  useEffect(() => {
    const subscription = AppState.addEventListener('change', (state) => {
      if (state === 'active') {
        // 后台返回只刷新权限状态，避免把已就绪的取景框短暂切回加载态。
        void refreshPermission(false, false);
      }
    });
    return () => subscription.remove();
  }, [refreshPermission]);

  const openSettings = () => {
    void Linking.openSettings().catch(() => {
      setPermissionError('无法打开系统设置，请手动到「设置 > zizi英语」中开启相机权限');
    });
  };

  const shoot = async () => {
    if (shooting || !cameraRef.current || !permission?.granted || !cameraReady) {
      return;
    }
    setShooting(true);
    setError('');
    try {
      // 原图交给书写页，上传前统一压缩到长边 1600、JPEG 0.8。
      const photo = await cameraRef.current.takePictureAsync();
      if (!photo?.uri) {
        setError('拍照失败，请重试');
        return;
      }
      const extension = photo.uri.toLowerCase().match(/\.([a-z0-9]+)(?:\?|$)/)?.[1];
      const safeExtension = extension && ['jpg', 'jpeg', 'png'].includes(extension) ? extension : 'jpg';
      stashCapturedPhoto({
        uri: photo.uri,
        name: `writing-${Date.now()}.${safeExtension}`,
        mimeType: safeExtension === 'png' ? 'image/png' : 'image/jpeg',
      });
      router.back();
    } catch {
      setError('拍照失败，请重试');
      setShooting(false);
    }
  };

  const flip = () => setFacing((current) => (current === 'back' ? 'front' : 'back'));

  const retryCamera = () => {
    setMountError('');
    setCameraReady(false);
    setCameraKey((current) => current + 1);
  };

  const waitingPermission = permissionLoading || (permission === null && !permissionError);

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title="拍摄书写照片" onBack={() => router.back()} />}
    >
      <View style={styles.body}>
        {waitingPermission ? (
          <View style={styles.center}>
            <ActivityIndicator color={tokens.colors.accent} />
            <Text style={styles.tipText}>正在请求相机权限…</Text>
          </View>
        ) : !permission?.granted ? (
          <View style={styles.center}>
            <Text style={styles.tipText}>
              {permission?.canAskAgain
                ? '需要相机权限才能拍照，请在系统弹窗中选择「允许」'
                : '相机权限已关闭，请在系统设置中允许「zizi英语」使用相机'}
            </Text>
            {permissionError ? <Text style={styles.errorText}>{permissionError}</Text> : null}
            {permission?.canAskAgain ? (
              <Pressable style={styles.grantButton} onPress={() => void refreshPermission(true)}>
                <Text style={styles.grantText}>重新授权</Text>
              </Pressable>
            ) : null}
            <Pressable style={styles.settingsButton} onPress={openSettings}>
              <Text style={styles.settingsText}>打开系统设置</Text>
            </Pressable>
          </View>
        ) : (
          <>
            <View style={styles.previewWrap}>
              <CameraView
                key={cameraKey}
                ref={cameraRef}
                style={styles.preview}
                facing={facing}
                enableTorch={false}
                onCameraReady={() => setCameraReady(true)}
                onMountError={(event) => setMountError(event.message || '相机启动失败')}
              />
              {!cameraReady && !mountError ? (
                <View style={styles.previewLoading}>
                  <ActivityIndicator color="#FFFFFF" />
                  <Text style={styles.previewLoadingText}>相机启动中…</Text>
                </View>
              ) : null}
              {mountError ? (
                <View style={styles.previewLoading}>
                  <Text style={styles.previewErrorText}>相机启动失败：{mountError}</Text>
                  <Text style={styles.previewHintText}>
                    请检查系统设置中的相机权限，或重启 App 后重试
                  </Text>
                  <View style={styles.previewActions}>
                    <Pressable style={styles.previewActionButton} onPress={retryCamera}>
                      <Text style={styles.previewActionText}>重试</Text>
                    </Pressable>
                    <Pressable style={styles.previewActionButton} onPress={openSettings}>
                      <Text style={styles.previewActionText}>打开系统设置</Text>
                    </Pressable>
                  </View>
                </View>
              ) : null}
            </View>
            {error ? <Text style={styles.errorText}>{error}</Text> : null}
            <View style={styles.controls}>
              <Pressable style={styles.flipButton} onPress={flip} hitSlop={12}>
                <Text style={styles.flipText}>翻转</Text>
              </Pressable>
              <Pressable
                testID="camera-shutter"
                onPress={() => void shoot()}
                disabled={shooting}
                style={({ pressed }) => [styles.shutter, pressed && styles.shutterPressed]}
              >
                {shooting ? (
                  <ActivityIndicator color={tokens.colors.onAccent} />
                ) : (
                  <Text style={styles.shutterText}>拍摄</Text>
                )}
              </Pressable>
            </View>
          </>
        )}
      </View>
    </Page>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    page: { flex: 1 },
    body: { flex: 1, padding: tokens.spacing.page, justifyContent: 'center' },
    center: { alignItems: 'center', gap: 12, padding: 24 },
    previewWrap: {
      borderRadius: tokens.radius.card,
      overflow: 'hidden',
      aspectRatio: '3 / 4' as unknown as number,
      backgroundColor: '#000',
    },
    preview: { flex: 1 },
    previewLoading: {
      position: 'absolute',
      top: 0,
      left: 0,
      right: 0,
      bottom: 0,
      backgroundColor: 'rgba(0,0,0,0.72)',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 10,
      padding: 24,
    },
    previewLoadingText: { color: '#FFFFFF', fontSize: 14 },
    previewErrorText: { color: '#FF8A3D', fontSize: 14, textAlign: 'center', fontWeight: '600' },
    previewHintText: { color: 'rgba(255,255,255,0.75)', fontSize: 13, textAlign: 'center', lineHeight: 20 },
    previewActions: { flexDirection: 'row', gap: 12, marginTop: 4 },
    previewActionButton: {
      borderWidth: 1,
      borderColor: 'rgba(255,255,255,0.45)',
      borderRadius: tokens.radius.pill,
      paddingVertical: 8,
      paddingHorizontal: 18,
    },
    previewActionText: { color: '#FFFFFF', fontSize: 13, fontWeight: '600' },
    controls: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 32, marginTop: 20 },
    shutter: {
      backgroundColor: tokens.colors.accent,
      borderRadius: tokens.radius.pill,
      paddingVertical: 14,
      paddingHorizontal: 40,
    },
    shutterPressed: { opacity: 0.8 },
    shutterText: { color: tokens.colors.onAccent, fontSize: 16, fontWeight: '600' },
    flipButton: {
      borderWidth: 1,
      borderColor: tokens.colors.lineStrong,
      borderRadius: tokens.radius.pill,
      paddingVertical: 12,
      paddingHorizontal: 24,
    },
    flipText: { color: tokens.colors.fg, fontSize: 15 },
    grantButton: {
      backgroundColor: tokens.colors.accent,
      borderRadius: tokens.radius.pill,
      paddingVertical: 10,
      paddingHorizontal: 24,
    },
    grantText: { color: tokens.colors.onAccent, fontSize: 15, fontWeight: '600' },
    settingsButton: {
      borderWidth: 1,
      borderColor: tokens.colors.lineStrong,
      borderRadius: tokens.radius.pill,
      paddingVertical: 10,
      paddingHorizontal: 24,
    },
    settingsText: { color: tokens.colors.fg, fontSize: 15, fontWeight: '600' },
    tipText: { color: tokens.colors.fg2, fontSize: 14, textAlign: 'center', lineHeight: 22 },
    errorText: { color: tokens.colors.danger, fontSize: 13, textAlign: 'center', marginTop: 10 },
  });
}
