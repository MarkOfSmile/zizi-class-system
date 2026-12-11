/**
 * 逐词 ✓/× 文本：读对绿色、读错/漏读红色。
 */
import React, { useMemo } from 'react';
import { StyleSheet, Text, type StyleProp, type TextStyle } from 'react-native';
import type { SpeechWordStatus } from '../../api/types';
import { useTheme } from '../../ui/theme';

export interface WordStatusTextProps {
  words: SpeechWordStatus[];
  fallback?: string;
  style?: StyleProp<TextStyle>;
}

export function WordStatusText({ words, fallback = '', style }: WordStatusTextProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  if (!words?.length) {
    return <Text style={[styles.base, style]}>{fallback}</Text>;
  }
  return (
    <Text style={[styles.base, style]}>
      {words.map((item, index) => (
        <Text
          key={`${item.word}-${index}`}
          style={item.status === 'CORRECT' ? styles.correct : styles.wrong}
        >
          {index > 0 ? ' ' : ''}
          {item.word}
        </Text>
      ))}
    </Text>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    base: { color: tokens.colors.fg, fontSize: 18, lineHeight: 28 },
    correct: { color: tokens.colors.success },
    wrong: { color: tokens.colors.danger },
  });
}
