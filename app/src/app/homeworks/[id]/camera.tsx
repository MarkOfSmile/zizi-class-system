/**
 * 写任务拍照页：expo-camera 自绘取景，拍完带参数返回 writing 页上传。
 *
 * <p>独立成页替代 expo-image-picker 的系统相机弹层——后者在 iOS 27 真机上
 * present 时机有黑屏问题。拍完通过 {@code router.back()} 携带
 * {@code capturedPhoto}（JSON 序列化的 {uri, name, mimeType}）返回。</p>
 */
import { useRouter } from 'expo-router';
import React, { useMemo, useRef, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import { NavBar, Page } from '../../../components/base';
import { useTheme } from '../../../ui/theme';

export default function HomeworkCameraScreen() {
  const router = useRouter();
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [permission, requestPermission] = useCameraPermissions();
  const cameraRef = useRef<CameraView>(null);
  const [facing, setFacing] = useState<'front' | 'back'>('back');
  const [shooting, setShooting] = useState(false);
  const [error, setError] = useState('');
  const [cameraReady, setCameraReady] = useState(false);
  const [mountError, setMountError] = useState('');

  const shoot = async () => {
    if (shooting || !cameraRef.current || !permission?.granted || !cameraReady) {
      return;
    }
    setShooting(true);
    setError('');
    try {
      const photo = await cameraRef.current.takePictureAsync({ quality: 0.8 });
      if (!photo?.uri) {
        setError('拍照失败，请重试');
        return;
      }
      const extension = photo.uri.toLowerCase().match(/\.([a-z0-9]+)(?:\?|$)/)?.[1];
      const safeExtension = extension && ['jpg', 'jpeg', 'png'].includes(extension) ? extension : 'jpg';
      router.setParams({
        capturedPhoto: JSON.stringify({
          uri: photo.uri,
          name: `writing-${Date.now()}.${safeExtension}`,
          mimeType: safeExtension === 'png' ? 'image/png' : 'image/jpeg',
        }),
      });
      router.back();
    } catch {
      setError('拍照失败，请重试');
      setShooting(false);
    }
  };

  const flip = () => setFacing((current) => (current === 'back' ? 'front' : 'back'));

  return (
    <Page
      scroll={false}
      contentStyle={styles.page}
      header={<NavBar title="拍摄书写照片" onBack={() => router.back()} />}
    >
      <View style={styles.body}>
        {permission === null ? (
          <ActivityIndicator color={tokens.colors.accent} style={styles.center} />
        ) : !permission.granted ? (
          <View style={styles.center}>
            <Text style={styles.tipText}>
              {permission.canAskAgain ? '需要相机权限才能拍照' : '相机权限被拒绝，请到系统设置中开启后重试'}
            </Text>
            {permission.canAskAgain ? (
              <Pressable style={styles.grantButton} onPress={() => void requestPermission()}>
                <Text style={styles.grantText}>授予权限</Text>
              </Pressable>
            ) : null}
          </View>
        ) : (
          <>
            <View style={styles.previewWrap}>
              <CameraView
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
    tipText: { color: tokens.colors.fg2, fontSize: 14, textAlign: 'center', lineHeight: 22 },
    errorText: { color: tokens.colors.danger, fontSize: 13, textAlign: 'center', marginTop: 10 },
  });
}
