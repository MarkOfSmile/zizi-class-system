/**
 * 头像：图片或首字占位；「我」使用反色。
 */
import React, { useMemo, useState } from 'react';
import { Image, StyleSheet, Text, View } from 'react-native';
import { useTheme } from '../../ui/theme';

export interface AvatarProps {
  name?: string | null;
  uri?: string | null;
  size?: number;
  /** true=当前用户头像（反色） */
  me?: boolean;
}

export function Avatar({ name, uri, size = 32, me = false }: AvatarProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const [failedUri, setFailedUri] = useState<string | null>(null);

  const dimension = { width: size, height: size, borderRadius: size / 2 };
  if (uri && failedUri !== uri) {
    return (
      <Image
        source={{ uri }}
        style={[styles.avatar, dimension]}
        onError={() => setFailedUri(uri)}
      />
    );
  }
  const char = (name || '客').trim().slice(0, 1) || '客';
  return (
    <View
      style={[
        styles.avatar,
        dimension,
        { backgroundColor: me ? tokens.colors.fg : tokens.colors.surface3 },
      ]}
    >
      <Text
        style={[
          styles.text,
          {
            fontSize: Math.max(10, Math.round(size * 0.4)),
            color: me ? tokens.colors.bg : tokens.colors.fg,
          },
        ]}
      >
        {char}
      </Text>
    </View>
  );
}

function createStyles(_tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    avatar: { alignItems: 'center', justifyContent: 'center', overflow: 'hidden' },
    text: { fontWeight: '600' },
  });
}
