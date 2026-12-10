package cn.fish.cloud.classbuddy.core.lesson.impl;

import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.LessonCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.LessonDetailDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.SaveLessonCommand;
import cn.fish.cloud.classbuddy.core.lesson.entity.SentenceInput;
import cn.fish.cloud.classbuddy.core.lesson.support.LessonConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonSentenceDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonSentenceEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 课文核心服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LessonCoreServiceImpl implements LessonCoreService {

    private static final int UNIT_NAME_MAX_LENGTH = 50;

    private static final int TITLE_MAX_LENGTH = 50;

    private static final int MIN_SENTENCE_COUNT = 1;

    private static final int MAX_SENTENCE_COUNT = 200;

    private static final int SENTENCE_MAX_LENGTH = 500;

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    private final TextbookDb textbookDb;

    private final FileCoreService fileCoreService;

    private final TransactionTemplate transactionTemplate;

    @Override
    public LessonDetailDTO detailForStudent(Long id) {
        LessonEntity lesson = requireLesson(id);
        return LessonConverter.toDetail(lesson, textbookName(lesson), lessonSentenceDb.queryByLesson(id));
    }

    @Override
    public AdminLessonDTO detailForAdmin(Long id) {
        LessonEntity lesson = requireLesson(id);
        return LessonConverter.toAdmin(lesson, textbookName(lesson), lessonSentenceDb.queryByLesson(id));
    }

    @Override
    public AdminLessonDTO create(Long textbookId, SaveLessonCommand command) {
        return transactionTemplate.execute(status -> {
            TextbookEntity textbook = textbookId == null ? null : textbookDb.queryById(textbookId);
            if (textbook == null) {
                throw TextbookErrorCode.TEXTBOOK_NOT_FOUND.toException();
            }
            NormalizedLesson normalized = normalize(command);
            LessonEntity lesson = new LessonEntity();
            lesson.setTextbookId(textbookId);
            lesson.setUnitName(normalized.unitName());
            lesson.setUnitSort(resolveUnitSort(textbookId, normalized.unitName()));
            lesson.setTitle(normalized.title());
            lesson.setContent(normalized.content());
            lesson.setSentenceCount(normalized.texts().size());
            lesson.setAudioReady(0);
            lessonDb.add(lesson);
            List<LessonSentenceEntity> sentences = new ArrayList<>(normalized.texts().size());
            for (int i = 0; i < normalized.texts().size(); i++) {
                LessonSentenceEntity sentence = new LessonSentenceEntity();
                sentence.setLessonId(lesson.getId());
                sentence.setSeq(i + 1);
                sentence.setText(normalized.texts().get(i));
                sentences.add(lessonSentenceDb.add(sentence));
            }
            return LessonConverter.toAdmin(lesson, textbook.getName(), sentences);
        });
    }

    @Override
    public AdminLessonDTO update(Long id, SaveLessonCommand command) {
        return transactionTemplate.execute(status -> {
            LessonEntity lesson = requireLesson(id);
            NormalizedLesson normalized = normalize(command);
            String textbookName = textbookName(lesson);
            List<LessonSentenceEntity> oldSentences = lessonSentenceDb.queryByLesson(id);
            List<LessonSentenceEntity> sentences = applySentences(id, oldSentences, normalized,
                    lesson.getAudioDurationMs());
            lesson.setUnitName(normalized.unitName());
            lesson.setUnitSort(resolveUnitSort(lesson.getTextbookId(), normalized.unitName()));
            lesson.setTitle(normalized.title());
            lesson.setContent(normalized.content());
            lesson.setSentenceCount(normalized.texts().size());
            boolean audioExists = hasText(lesson.getAudioFileId());
            boolean allTimed = sentences.stream().allMatch(this::hasTiming);
            lesson.setAudioReady(audioExists && allTimed ? 1 : 0);
            if (lessonDb.update(lesson) == 0) {
                throw TextbookErrorCode.LESSON_NOT_FOUND.toException();
            }
            return LessonConverter.toAdmin(lesson, textbookName, sentences);
        });
    }

    @Override
    public void remove(Long id) {
        String audioFileId = transactionTemplate.execute(status -> {
            LessonEntity lesson = requireLesson(id);
            lessonSentenceDb.removeByLesson(id);
            if (lessonDb.remove(id) == 0) {
                throw TextbookErrorCode.LESSON_NOT_FOUND.toException();
            }
            return lesson.getAudioFileId();
        });
        if (audioFileId != null && !audioFileId.isBlank()) {
            deleteAudioQuietly(audioFileId);
        }
    }

    /**
     * 按句子 id 合并已有时间轴并更新句子列表。
     *
     * <p>先把全部旧句 seq 改为唯一负值（取旧 seq 的相反数，避免雪花 id 超出 INTEGER），
     * 再按新顺序更新/新增句子，最后逻辑删除未匹配旧句；新句按相邻边界与字符占比估算时间。</p>
     */
    private List<LessonSentenceEntity> applySentences(Long lessonId, List<LessonSentenceEntity> oldSentences,
                                                      NormalizedLesson normalized, Integer audioDurationMs) {
        Map<Long, LessonSentenceEntity> unmatched = new HashMap<>();
        for (LessonSentenceEntity old : oldSentences) {
            unmatched.put(old.getId(), old);
            old.setSeq(-old.getSeq());
            lessonSentenceDb.update(old);
        }
        List<LessonSentenceEntity> ordered = new ArrayList<>(normalized.texts().size());
        for (int i = 0; i < normalized.texts().size(); i++) {
            SentenceInput input = normalized.inputs().get(i);
            LessonSentenceEntity matched = input.getId() == null ? null : unmatched.remove(input.getId());
            if (matched != null) {
                matched.setSeq(i + 1);
                matched.setText(normalized.texts().get(i));
                lessonSentenceDb.update(matched);
                ordered.add(matched);
                continue;
            }
            LessonSentenceEntity sentence = new LessonSentenceEntity();
            sentence.setLessonId(lessonId);
            sentence.setSeq(i + 1);
            sentence.setText(normalized.texts().get(i));
            ordered.add(lessonSentenceDb.add(sentence));
        }
        for (LessonSentenceEntity removed : unmatched.values()) {
            lessonSentenceDb.remove(removed.getId());
        }
        estimateNewSentences(ordered, audioDurationMs);
        return ordered;
    }

    /**
     * 为没有时间轴的新句估算起止时间；已有时间的句子保持不变。
     */
    private void estimateNewSentences(List<LessonSentenceEntity> ordered, Integer durationMs) {
        if (durationMs == null || durationMs <= 0) {
            return;
        }
        int index = 0;
        while (index < ordered.size()) {
            if (hasTiming(ordered.get(index))) {
                index++;
                continue;
            }
            int endExclusive = index;
            while (endExclusive < ordered.size() && !hasTiming(ordered.get(endExclusive))) {
                endExclusive++;
            }
            int prevEnd = index > 0 && ordered.get(index - 1).getEndMs() != null
                    ? ordered.get(index - 1).getEndMs() : 0;
            int nextStart = endExclusive < ordered.size() && ordered.get(endExclusive).getStartMs() != null
                    ? ordered.get(endExclusive).getStartMs() : durationMs;
            assignRun(ordered, index, endExclusive, prevEnd, nextStart, durationMs);
            index = endExclusive;
        }
    }

    /**
     * 在相邻已知边界之间按去空白字符长度占比分配时间。
     *
     * <p>自动定位结果首尾相接，新增句的 prevEnd 与 nextStart 可能相等（区间宽度为 0）；
     * 此时回退到前后相邻句的时间跨度，仍保证 0≤start&lt;end≤duration。</p>
     */
    private void assignRun(List<LessonSentenceEntity> ordered, int runStart, int runEnd, int prevEnd, int nextStart,
                           int durationMs) {
        List<LessonSentenceEntity> run = ordered.subList(runStart, runEnd);
        int count = run.size();
        long lower = Math.max(0, Math.min(prevEnd, durationMs));
        long upper = Math.max(0, Math.min(nextStart, durationMs));
        if (upper - lower < count) {
            lower = runStart > 0 && ordered.get(runStart - 1).getStartMs() != null
                    ? ordered.get(runStart - 1).getStartMs() : 0;
            upper = runEnd < ordered.size() && ordered.get(runEnd).getEndMs() != null
                    ? ordered.get(runEnd).getEndMs() : durationMs;
            lower = Math.max(0, Math.min(lower, durationMs));
            upper = Math.max(0, Math.min(upper, durationMs));
        }
        if (upper - lower < count) {
            lower = 0;
            upper = durationMs;
        }
        if (upper - lower < count) {
            return;
        }
        long[] boundaries = proportionalBoundaries(run, lower, upper);
        for (int i = 0; i < count; i++) {
            int start = (int) boundaries[i];
            int end = (int) boundaries[i + 1];
            run.get(i).setStartMs(start);
            run.get(i).setEndMs(end);
            lessonSentenceDb.updateTiming(run.get(i).getId(), start, end);
        }
    }

    private long[] proportionalBoundaries(List<LessonSentenceEntity> run, long lower, long upper) {
        int count = run.size();
        long span = upper - lower;
        int[] weights = new int[count];
        long totalWeight = 0;
        for (int i = 0; i < count; i++) {
            weights[i] = Math.max(1, strippedLength(run.get(i).getText()));
            totalWeight += weights[i];
        }
        long[] boundaries = new long[count + 1];
        boundaries[0] = lower;
        boundaries[count] = upper;
        long cumulative = 0;
        for (int i = 1; i < count; i++) {
            cumulative += weights[i - 1];
            boundaries[i] = lower + span * cumulative / totalWeight;
        }
        for (int i = 1; i <= count; i++) {
            boundaries[i] = Math.max(boundaries[i], boundaries[i - 1] + 1);
        }
        return boundaries;
    }

    private int resolveUnitSort(Long textbookId, String unitName) {
        LessonEntity existing = textbookId == null ? null : lessonDb.queryFirstByUnit(textbookId, unitName);
        if (existing != null && existing.getUnitSort() != null) {
            return existing.getUnitSort();
        }
        Integer max = textbookId == null ? null : lessonDb.queryMaxUnitSort(textbookId);
        return max == null ? 1 : max + 1;
    }

    private NormalizedLesson normalize(SaveLessonCommand command) {
        SaveLessonCommand body = command == null ? new SaveLessonCommand() : command;
        String unitName = trim(body.getUnitName());
        if (unitName.isEmpty() || unitName.length() > UNIT_NAME_MAX_LENGTH) {
            throw TextbookErrorCode.LESSON_UNIT_NAME_INVALID.toException();
        }
        String title = trim(body.getTitle());
        if (title.isEmpty() || title.length() > TITLE_MAX_LENGTH) {
            throw TextbookErrorCode.LESSON_TITLE_INVALID.toException();
        }
        String content = trim(body.getContent());
        if (content.isEmpty()) {
            throw TextbookErrorCode.LESSON_CONTENT_INVALID.toException();
        }
        List<SentenceInput> inputs = body.getSentences();
        if (inputs == null || inputs.size() < MIN_SENTENCE_COUNT || inputs.size() > MAX_SENTENCE_COUNT) {
            throw TextbookErrorCode.LESSON_CONTENT_INVALID.toException();
        }
        List<String> texts = new ArrayList<>(inputs.size());
        for (SentenceInput input : inputs) {
            String text = input == null ? "" : trim(input.getText());
            if (text.isEmpty() || text.length() > SENTENCE_MAX_LENGTH) {
                throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
            }
            texts.add(text);
        }
        return new NormalizedLesson(unitName, title, content, inputs, texts);
    }

    private LessonEntity requireLesson(Long id) {
        LessonEntity entity = id == null ? null : lessonDb.queryById(id);
        if (entity == null) {
            throw TextbookErrorCode.LESSON_NOT_FOUND.toException();
        }
        return entity;
    }

    private String textbookName(LessonEntity lesson) {
        TextbookEntity textbook = lesson.getTextbookId() == null ? null : textbookDb.queryById(lesson.getTextbookId());
        return textbook == null ? "" : textbook.getName();
    }

    private boolean hasTiming(LessonSentenceEntity sentence) {
        return sentence.getStartMs() != null && sentence.getEndMs() != null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static int strippedLength(String text) {
        return text == null ? 0 : text.replaceAll("\\s+", "").length();
    }

    /**
     * 尽力删除示范音频文件；失败只记录日志，不影响课文删除结果。
     */
    private void deleteAudioQuietly(String fileId) {
        try {
            fileCoreService.delete(fileId);
        }
        catch (RuntimeException e) {
            log.warn("删除课文示范音频文件失败，fileId={}", fileId, e);
        }
    }

    /**
     * 规范化后的课文命令。
     */
    private record NormalizedLesson(String unitName, String title, String content,
                                    List<SentenceInput> inputs, List<String> texts) {
    }
}
