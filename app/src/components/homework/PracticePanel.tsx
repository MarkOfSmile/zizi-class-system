/**
 * 跟读页底部操作栏：模式切换、自动提交、范读/录音、跟读句子列表与本次结果。
 */
import React, { useMemo } from 'react';
import { Pressable, StyleSheet, Switch, Text, View } from 'react-native';
import type { AssignmentSection, AssignmentSentence, WordIssue } from '../../api/types';
import { countdownText } from '../../utils/assignmentSpeech';
import { useTheme } from '../../ui/theme';
import { BottomSheet } from '../base/BottomSheet';
import { PrimaryButton, SecondaryButton } from '../base/Buttons';
import { Segmented } from '../base/Segmented';
import { StatusTag } from '../base/Tags';

export type PracticeMode = 'follow' | 'read' | 'recite';

export interface FollowSentenceResult {
  score: number;
  errorWords: WordIssue[];
}

export interface PracticePanelProps {
  visible: boolean;
  onClose: () => void;
  section: AssignmentSection | null;
  mode: PracticeMode;
  onModeChange: (mode: PracticeMode) => void;
  followSupported: boolean;
  readScoreLine: number;
  reciteScoreLine: number;
  readValidCount: number;
  readValid: number;
  readCompleted: boolean;
  recitePassed: boolean;
  readEnabled: boolean;
  reciteEnabled: boolean;
  autoSubmit: boolean;
  onAutoSubmitChange: (value: boolean) => void;
  autoDelayMs: number | null;
  recording: boolean;
  preparing: boolean;
  evaluating: boolean;
  elapsedMs: number;
  hasAudio: boolean;
  audioReady: boolean;
  audioError: string | null;
  playing: boolean;
  onPlayDemo: () => void;
  onStart: () => void;
  onStop: () => void;
  lastScore: number | null;
  lastStatus: string | null;
  onViewReport: () => void;
  followSentences: AssignmentSentence[];
  currentSeq: number;
  followResults: Record<number, FollowSentenceResult>;
  onSelectSeq: (seq: number) => void;
  onEndPractice: () => void;
  supported: boolean;
  revealText: boolean;
  onToggleReveal: () => void;
  /** 操作栏内提示：录音/评分失败原因等，必须显示在弹层内部才可见。 */
  notice?: string | null;
}

function modeSubtitle(
  props: PracticePanelProps,
): string {
  const { section, mode, readScoreLine, reciteScoreLine, readValidCount, readValid, readEnabled, reciteEnabled } = props;
  if (!section) {
    return '';
  }
  if (mode === 'read' && readEnabled) {
    return `作业 · 读分数线 ${readScoreLine} · 有效 ${readValid}/${readValidCount}`;
  }
  if (mode === 'recite' && reciteEnabled) {
    return `作业 · 背分数线 ${reciteScoreLine}${props.recitePassed ? ' · 已达标' : ' · 未达标'}`;
  }
  return '自主练习 · 不计入作业';
}

function taskTone(completed: boolean): 'success' | 'pending' | 'danger' {
  return completed ? 'success' : 'pending';
}

export function PracticePanel(props: PracticePanelProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const {
    visible,
    onClose,
    section,
    mode,
    onModeChange,
    recording,
    preparing,
    evaluating,
    elapsedMs,
    autoSubmit,
    autoDelayMs,
    lastScore,
    lastStatus,
    followSentences,
    currentSeq,
    followResults,
  } = props;

  const countdownMs = autoDelayMs == null ? null : Math.max(0, autoDelayMs - elapsedMs);
  const options = [
    { value: 'follow' as PracticeMode, label: '跟读', disabled: !props.followSupported },
    { value: 'read' as PracticeMode, label: '朗读', disabled: !section?.text },
    { value: 'recite' as PracticeMode, label: '背诵', disabled: !section?.text },
  ];

  return (
    <BottomSheet
      visible={visible}
      title={section ? `${section.pageNo} 页 ${section.sectionCode} 块 · ${section.sectionTitle}` : '跟读'}
      onClose={onClose}
      maxHeightRatio={0.9}
    >
      {section ? (
        <View style={styles.body}>
          <View style={styles.subRow}>
            <Text style={styles.subtitle}>{modeSubtitle(props)}</Text>
            {lastScore != null ? (
              <StatusTag tone={lastStatus === 'passed' ? 'success' : 'pending'}>{lastScore} 分</StatusTag>
            ) : null}
          </View>

          <Segmented<PracticeMode>
            options={options}
            value={mode}
            onChange={(next) => {
              if (!recording && !preparing && !evaluating) {
                onModeChange(next);
              }
            }}
          />

          <View style={styles.autoRow}>
            <Text style={styles.autoLabel}>自动提交</Text>
            <Switch
              value={autoSubmit}
              disabled={autoDelayMs == null}
              onValueChange={props.onAutoSubmitChange}
              trackColor={{ true: tokens.colors.accent, false: tokens.colors.surface3 }}
              thumbColor="#FFFFFF"
            />
            <Text style={styles.autoHint}>
              {autoDelayMs == null
                ? mode === 'follow'
                  ? '无逐句时间，自动提交不可用'
                  : '无范读，自动提交不可用'
                : `范读 ${Math.round((autoDelayMs - 2000) / 1000)}s · 倒计时 ${Math.round(autoDelayMs / 1000)}s`}
            </Text>
          </View>

          {props.notice ? (
            <Text style={styles.notice} accessibilityLiveRegion="polite">{props.notice}</Text>
          ) : null}

          {recording ? (
            <View style={styles.recording}>
              <View style={styles.recordingHead}>
                <View style={styles.dot} />
                <Text style={styles.recordingText}>{preparing ? '准备中…' : '录音中'}</Text>
                <Text style={styles.recordingTime}>
                  {countdownMs != null ? countdownText(countdownMs / 1000) : countdownText(elapsedMs / 1000)}
                </Text>
              </View>
              <View style={styles.track}>
                <View
                  style={[
                    styles.fill,
                    {
                      width: `${autoDelayMs == null
                        ? 0
                        : Math.min(100, Math.max(0, (elapsedMs / autoDelayMs) * 100))}%`,
                    },
                  ]}
                />
              </View>
              <PrimaryButton title="停止并提交" onPress={props.onStop} block />
            </View>
          ) : (
            <View style={styles.actions}>
              <SecondaryButton
                title={props.playing ? '范读播放中' : '▶ 范读'}
                onPress={props.onPlayDemo}
                disabled={!props.hasAudio || !props.audioReady || props.playing}
                loading={!props.audioReady && props.hasAudio}
                style={styles.actionButton}
              />
              <PrimaryButton
                title={evaluating ? '评分中…' : props.supported ? '开始录音' : '当前设备暂不支持'}
                onPress={props.onStart}
                disabled={!props.supported || evaluating || preparing}
                loading={evaluating || preparing}
                style={styles.actionButton}
              />
            </View>
          )}
          {props.audioError ? <Text style={styles.error}>{props.audioError}</Text> : null}
          {!props.hasAudio ? <Text style={styles.hint}>本段无范读，仍可直接朗读/背诵。</Text> : null}
          {!props.supported ? <Text style={styles.hint}>可查看课本页与报告，录音评测仅在 iOS 支持。</Text> : null}

          {lastScore != null && mode !== 'follow' ? (
            <View style={styles.resultRow}>
              <Text style={styles.resultText}>
                {mode === 'read'
                  ? `本次 ${lastScore} 分 · ${lastStatus === 'passed' ? '计入有效' : '未达分数线'}`
                  : `本次 ${lastScore} 分 · ${lastStatus === 'passed' ? '已达标' : '未达标'}`}
              </Text>
              <Pressable onPress={props.onViewReport} hitSlop={8}>
                <Text style={styles.link}>查看报告 ›</Text>
              </Pressable>
            </View>
          ) : null}

          {mode === 'recite' ? (
            <Pressable onPress={props.onToggleReveal} hitSlop={8}>
              <Text style={styles.link}>{props.revealText ? '隐藏原文' : '查看原文'}</Text>
            </Pressable>
          ) : null}

          {mode === 'follow' ? (
            <View style={styles.followWrap}>
              <View style={styles.followHead}>
                <Text style={styles.followTitle}>逐句跟读</Text>
                <Pressable onPress={props.onEndPractice} hitSlop={8}>
                  <Text style={styles.link}>结束练习</Text>
                </Pressable>
              </View>
              {followSentences.map((sentence) => {
                const result = followResults[sentence.seq];
                const active = sentence.seq === currentSeq;
                return (
                  <Pressable
                    key={sentence.seq}
                    onPress={() => {
                      if (!recording && !preparing && !evaluating) {
                        props.onSelectSeq(sentence.seq);
                      }
                    }}
                    style={[styles.sentenceRow, active && styles.sentenceActive]}
                  >
                    <View style={styles.sentenceMain}>
                      <Text style={[styles.sentenceText, active && styles.sentenceTextActive]}>
                        {sentence.seq}. {sentence.text}
                      </Text>
                      {result?.errorWords?.length ? (
                        <Text style={styles.sentenceIssue} numberOfLines={1}>
                          {result.errorWords
                            .slice(0, 3)
                            .map((issue) => `${issue.type === 'MISSING' ? '漏读' : issue.type === 'EXTRA' ? '多读' : '读错'} ${issue.word}`)
                            .join(' · ')}
                        </Text>
                      ) : null}
                    </View>
                    <Text style={[styles.sentenceScore, result && result.score >= 60 && styles.sentenceScorePass]}>
                      {result ? result.score : '—'}
                    </Text>
                  </Pressable>
                );
              })}
              <Text style={styles.hint}>跟读只在本机练习，不计入作业；完成至少一句后可保存练习记录。</Text>
            </View>
          ) : null}

          {mode === 'read' && props.readEnabled ? (
            <StatusTag tone={taskTone(props.readCompleted)}>
              {props.readCompleted ? '读任务已完成' : `有效 ${props.readValid}/${props.readValidCount}`}
            </StatusTag>
          ) : null}
          {mode === 'recite' && props.reciteEnabled ? (
            <StatusTag tone={props.recitePassed ? 'success' : 'danger'}>
              {props.recitePassed ? '背诵已达标' : '背诵未达标'}
            </StatusTag>
          ) : null}
          <Pressable onPress={onClose} hitSlop={8}>
            <Text style={styles.close}>收起操作栏</Text>
          </Pressable>
        </View>
      ) : null}
    </BottomSheet>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    body: { gap: 12, paddingBottom: 8 },
    subRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    subtitle: { flex: 1, fontSize: 12, color: tokens.colors.fg3 },
    autoRow: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    autoLabel: { fontSize: 13, fontWeight: '600', color: tokens.colors.fg },
    autoHint: { flex: 1, fontSize: 11, color: tokens.colors.fg3, textAlign: 'right' },
    notice: { fontSize: 12, lineHeight: 17, color: tokens.colors.danger },
    recording: { gap: 10 },
    recordingHead: { flexDirection: 'row', alignItems: 'center', gap: 8 },
    dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: tokens.colors.danger },
    recordingText: { flex: 1, fontSize: 13, fontWeight: '600', color: tokens.colors.fg },
    recordingTime: { fontSize: 13, fontVariant: ['tabular-nums'], color: tokens.colors.fg2 },
    track: { height: 4, borderRadius: 2, backgroundColor: tokens.colors.surface3, overflow: 'hidden' },
    fill: { height: 4, borderRadius: 2, backgroundColor: tokens.colors.accent },
    actions: { flexDirection: 'row', gap: 10 },
    actionButton: { flex: 1 },
    error: { fontSize: 12, color: tokens.colors.danger },
    hint: { fontSize: 11, lineHeight: 17, color: tokens.colors.fg3 },
    resultRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
    resultText: { flex: 1, fontSize: 12.5, color: tokens.colors.fg2 },
    link: { fontSize: 12.5, fontWeight: '600', color: tokens.colors.accent },
    followWrap: { gap: 8, borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: tokens.colors.line, paddingTop: 10 },
    followHead: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
    followTitle: { fontSize: 13, fontWeight: '700', color: tokens.colors.fg },
    sentenceRow: {
      flexDirection: 'row',
      alignItems: 'center',
      gap: 10,
      paddingVertical: 8,
      paddingHorizontal: 10,
      borderRadius: tokens.radius.thumb,
      backgroundColor: tokens.colors.surface2,
    },
    sentenceActive: { backgroundColor: tokens.colors.surface3 },
    sentenceMain: { flex: 1, gap: 2 },
    sentenceText: { fontSize: 12.5, color: tokens.colors.fg2 },
    sentenceTextActive: { color: tokens.colors.fg, fontWeight: '600' },
    sentenceIssue: { fontSize: 10.5, color: tokens.colors.danger },
    sentenceScore: { fontSize: 15, fontWeight: '700', color: tokens.colors.fg3 },
    sentenceScorePass: { color: tokens.colors.success },
    close: { textAlign: 'center', fontSize: 12, color: tokens.colors.fg3, paddingTop: 4 },
  });
}
