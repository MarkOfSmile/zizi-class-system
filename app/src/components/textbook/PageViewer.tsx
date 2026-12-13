/**
 * 课本整页查看器：页图铺满、板块框叠加、左右翻页、选中高亮与背诵遮罩。
 *
 * <p>发布作业、学生跟读页共用；板块框坐标是相对页图的 0~1 比例。</p>
 */
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  FlatList,
  Image,
  Pressable,
  StyleSheet,
  Text,
  useWindowDimensions,
  View,
} from 'react-native';
import type { AssignmentPage, AssignmentSection } from '../../api/types';
import { useTheme } from '../../ui/theme';

export interface PageViewerProps {
  pages: AssignmentPage[];
  currentPageNo: number;
  onPageChange: (pageNo: number) => void;
  selectedSectionId?: string | null;
  onSelectSection?: (section: AssignmentSection) => void;
  mode: 'follow' | 'read' | 'recite';
  reciteMaskSectionId?: string | null;
  showMarks?: boolean;
  bottomOverlay?: React.ReactNode;
}

/** 缺省页图比例（宽/高）。 */
const FALLBACK_WIDTH = 1000;
const FALLBACK_HEIGHT = 1400;

function sectionMarks(section: AssignmentSection): string | null {
  if (section.readEnabled && section.reciteEnabled) {
    return '读+背';
  }
  if (section.readEnabled) {
    return '读';
  }
  if (section.reciteEnabled) {
    return '背';
  }
  return null;
}

export function PageViewer({
  pages,
  currentPageNo,
  onPageChange,
  selectedSectionId,
  onSelectSection,
  mode,
  reciteMaskSectionId,
  showMarks = true,
  bottomOverlay,
}: PageViewerProps) {
  const { tokens } = useTheme();
  const styles = useMemo(() => createStyles(tokens), [tokens]);
  const { width } = useWindowDimensions();
  const listRef = useRef<FlatList<AssignmentPage>>(null);
  const [failedPages, setFailedPages] = useState<Record<number, boolean>>({});

  const orderedPages = useMemo(
    () => [...pages].sort((left, right) => left.pageNo - right.pageNo),
    [pages],
  );
  const pageIndex = Math.max(0, orderedPages.findIndex((page) => page.pageNo === currentPageNo));

  useEffect(() => {
    if (orderedPages.length === 0) {
      return;
    }
    listRef.current?.scrollToIndex({ index: Math.min(pageIndex, orderedPages.length - 1), animated: false });
  }, [orderedPages.length, pageIndex]);

  const current = orderedPages[pageIndex] ?? null;
  const goPage = useCallback((offset: number) => {
    const next = orderedPages[pageIndex + offset];
    if (next) {
      onPageChange(next.pageNo);
    }
  }, [onPageChange, orderedPages, pageIndex]);

  const retryImage = (pageNo: number) => {
    setFailedPages((currentFailed) => ({ ...currentFailed, [pageNo]: false }));
  };

  const renderPage = ({ item }: { item: AssignmentPage }) => {
    const widthValue = item.pageImageWidth && item.pageImageWidth > 0 ? item.pageImageWidth : FALLBACK_WIDTH;
    const heightValue = item.pageImageHeight && item.pageImageHeight > 0 ? item.pageImageHeight : FALLBACK_HEIGHT;
    const imageHeight = Math.round((width * heightValue) / widthValue);
    const failed = failedPages[item.pageNo] === true;
    return (
      <View style={{ width, paddingHorizontal: tokens.spacing.page }}>
        <View style={[styles.page, { height: imageHeight }]}>
          {item.pageImageUrl && !failed ? (
            <Image
              source={{ uri: item.pageImageUrl }}
              style={StyleSheet.absoluteFill}
              resizeMode="contain"
              onError={() => setFailedPages((currentFailed) => ({ ...currentFailed, [item.pageNo]: true }))}
            />
          ) : (
            <View style={styles.placeholder}>
              <Text style={styles.placeholderText}>{failed ? '页图加载失败' : '暂无页图'}</Text>
              {failed ? (
                <Pressable onPress={() => retryImage(item.pageNo)} hitSlop={8}>
                  <Text style={styles.retry}>重试</Text>
                </Pressable>
              ) : null}
            </View>
          )}
          {item.sections.map((section) => {
            const selected = selectedSectionId != null
              && (section.id === selectedSectionId
                || String(section.sourceSectionId) === selectedSectionId);
            const masked = section.id != null
              && section.id === reciteMaskSectionId
              && mode === 'recite';
            const marks = showMarks ? sectionMarks(section) : null;
            return (
              <Pressable
                key={section.id ?? `${section.sourceSectionId}-${section.sort}`}
                disabled={!onSelectSection}
                onPress={() => onSelectSection?.(section)}
                style={[
                  styles.box,
                  {
                    left: `${Math.max(0, Math.min(1, section.boxX)) * 100}%`,
                    top: `${Math.max(0, Math.min(1, section.boxY)) * 100}%`,
                    width: `${Math.max(0.01, Math.min(1, section.boxW)) * 100}%`,
                    height: `${Math.max(0.01, Math.min(1, section.boxH)) * 100}%`,
                  },
                  selected && styles.boxSelected,
                ]}
              >
                <View style={[styles.code, selected && styles.codeSelected]}>
                  <Text style={[styles.codeText, selected && styles.codeTextSelected]}>
                    {section.sectionCode}
                  </Text>
                </View>
                {marks ? (
                  <View style={styles.mark}>
                    <Text style={styles.markText}>{marks}</Text>
                  </View>
                ) : null}
                {masked ? (
                  <View style={styles.mask}>
                    <Text style={styles.maskText}>闭卷背诵</Text>
                    <Text style={styles.maskHint}>评分后显示原文</Text>
                  </View>
                ) : null}
              </Pressable>
            );
          })}
        </View>
      </View>
    );
  };

  return (
    <View style={styles.wrap}>
      <FlatList
        ref={listRef}
        data={orderedPages}
        keyExtractor={(item) => String(item.pageNo)}
        horizontal
        pagingEnabled
        showsHorizontalScrollIndicator={false}
        getItemLayout={(_, index) => ({ length: width, offset: width * index, index })}
        initialScrollIndex={orderedPages.length > 0
          ? Math.min(pageIndex, orderedPages.length - 1)
          : undefined}
        renderItem={renderPage}
        onMomentumScrollEnd={(event) => {
          const index = Math.round(event.nativeEvent.contentOffset.x / width);
          const target = orderedPages[index];
          if (target && target.pageNo !== currentPageNo) {
            onPageChange(target.pageNo);
          }
        }}
      />
      <View style={styles.indicator}>
        <Pressable onPress={() => goPage(-1)} disabled={pageIndex <= 0} hitSlop={10}>
          <Text style={[styles.arrow, pageIndex <= 0 && styles.arrowDisabled]}>‹</Text>
        </Pressable>
        <Text style={styles.indicatorText}>
          {current ? `第 ${current.pageNo} 页 / 共 ${orderedPages.length} 页` : '暂无课本页'}
        </Text>
        <Pressable onPress={() => goPage(1)} disabled={pageIndex >= orderedPages.length - 1} hitSlop={10}>
          <Text
            style={[
              styles.arrow,
              pageIndex >= orderedPages.length - 1 && styles.arrowDisabled,
            ]}
          >
            ›
          </Text>
        </Pressable>
      </View>
      {bottomOverlay}
    </View>
  );
}

function createStyles(tokens: ReturnType<typeof useTheme>['tokens']) {
  return StyleSheet.create({
    wrap: { flex: 1, backgroundColor: tokens.colors.bg },
    page: {
      backgroundColor: tokens.colors.surface,
      borderRadius: tokens.radius.item,
      overflow: 'hidden',
    },
    placeholder: {
      position: 'absolute',
      left: 0,
      right: 0,
      top: 0,
      bottom: 0,
      alignItems: 'center',
      justifyContent: 'center',
      gap: 6,
      backgroundColor: tokens.colors.surface2,
    },
    placeholderText: { fontSize: 13, color: tokens.colors.fg3 },
    retry: { fontSize: 13, fontWeight: '600', color: tokens.colors.accent },
    box: {
      position: 'absolute',
      borderWidth: 1.5,
      borderColor: 'rgba(196,62,10,.35)',
      borderRadius: 8,
    },
    boxSelected: { borderColor: tokens.colors.accent, borderWidth: 2.5 },
    code: {
      position: 'absolute',
      left: 6,
      top: 6,
      minWidth: 22,
      height: 22,
      paddingHorizontal: 5,
      borderRadius: 11,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: tokens.colors.surface2,
    },
    codeSelected: { backgroundColor: tokens.colors.accent },
    codeText: { fontSize: 11, fontWeight: '700', color: tokens.colors.fg2 },
    codeTextSelected: { color: tokens.colors.onAccent },
    mark: {
      position: 'absolute',
      right: 6,
      top: 6,
      paddingHorizontal: 7,
      paddingVertical: 2,
      borderRadius: tokens.radius.pill,
      backgroundColor: tokens.colors.accent,
    },
    markText: { fontSize: 10, fontWeight: '700', color: tokens.colors.onAccent },
    mask: {
      position: 'absolute',
      left: 0,
      right: 0,
      top: 0,
      bottom: 0,
      borderRadius: 6,
      alignItems: 'center',
      justifyContent: 'center',
      backgroundColor: 'rgba(33,28,23,.72)',
    },
    maskText: { fontSize: 15, fontWeight: '700', color: '#FFFFFF' },
    maskHint: { marginTop: 4, fontSize: 11, color: 'rgba(255,255,255,.8)' },
    indicator: {
      flexDirection: 'row',
      alignItems: 'center',
      justifyContent: 'center',
      gap: 14,
      paddingVertical: 6,
    },
    indicatorText: { fontSize: 12, color: tokens.colors.fg3 },
    arrow: { fontSize: 22, fontWeight: '600', color: tokens.colors.fg2, paddingHorizontal: 6 },
    arrowDisabled: { color: tokens.colors.lineStrong },
  });
}
