package cn.fish.cloud.classbuddy.core.reading.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.reading.ReadingRecordCoreService;
import cn.fish.cloud.classbuddy.core.reading.entity.CreateReadingRecordCommand;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordAggregateDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordDetailDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.ReadingRecordSummaryDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.SnapshotSentenceDTO;
import cn.fish.cloud.classbuddy.core.reading.entity.WordIssueDTO;
import cn.fish.cloud.classbuddy.core.reading.support.ReadingRecordConverter;
import cn.fish.cloud.classbuddy.core.speech.entity.IssueType;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.ReadingRecordDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity.ReadingRecordEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 朗读记录核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class ReadingRecordCoreServiceImpl implements ReadingRecordCoreService {

    private static final int TEXTBOOK_NAME_MAX_LENGTH = 20;

    private static final int UNIT_NAME_MAX_LENGTH = 50;

    private static final int LESSON_TITLE_MAX_LENGTH = 50;

    private static final int MIN_TOTAL_COUNT = 1;

    private static final int MAX_TOTAL_COUNT = 200;

    private static final int SENTENCE_MAX_LENGTH = 500;

    private static final int WORD_MAX_LENGTH = 50;

    private static final int MIN_SCORE = 0;

    private static final int MAX_SCORE = 100;

    private static final long MAX_PAGE_SIZE = 100;

    private final ReadingRecordDb readingRecordDb;

    @Override
    public ReadingRecordDetailDTO create(Long userId, CreateReadingRecordCommand command) {
        NormalizedRecord record = normalize(command);
        ReadingRecordEntity entity = new ReadingRecordEntity();
        entity.setUserId(userId);
        entity.setLessonId(record.lessonId());
        entity.setTextbookName(record.textbookName());
        entity.setUnitName(record.unitName());
        entity.setLessonTitle(record.lessonTitle());
        entity.setTotalScore(record.totalScore());
        entity.setPracticedCount(record.sentences().size());
        entity.setTotalCount(record.totalCount());
        entity.setCompleted(record.sentences().size() == record.totalCount() ? 1 : 0);
        entity.setSentenceSnapshot(JSON.toJSONString(record.sentences()));
        entity.setPracticedAt(LocalDateTime.now());
        readingRecordDb.add(entity);
        return ReadingRecordConverter.toDetail(entity, record.sentences());
    }

    @Override
    public List<ReadingRecordAggregateDTO> summary(Long userId) {
        return readingRecordDb.aggregateByUser(userId).stream()
                .map(ReadingRecordConverter::toAggregate)
                .toList();
    }

    @Override
    public PageData<ReadingRecordSummaryDTO> queryPage(Long userId, Long lessonId, long pageNum, long pageSize) {
        if (lessonId == null || pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw TextbookErrorCode.PAGE_INVALID.toException();
        }
        return readingRecordDb.queryPage(userId, lessonId, pageNum, pageSize)
                .map(ReadingRecordConverter::toSummary);
    }

    @Override
    public ReadingRecordDetailDTO detail(Long userId, Long id) {
        ReadingRecordEntity entity = id == null ? null : readingRecordDb.queryById(id);
        if (entity == null || userId == null || !userId.equals(entity.getUserId())) {
            throw TextbookErrorCode.READING_RECORD_NOT_FOUND.toException();
        }
        return ReadingRecordConverter.toDetail(entity, parseSnapshot(entity.getSentenceSnapshot()));
    }

    /**
     * 校验并规范化新建记录命令。
     */
    private NormalizedRecord normalize(CreateReadingRecordCommand command) {
        CreateReadingRecordCommand body = command == null ? new CreateReadingRecordCommand() : command;
        if (body.getLessonId() == null) {
            throw TextbookErrorCode.LESSON_CONTENT_INVALID.toException();
        }
        String textbookName = normalizeRecordText(body.getTextbookName(), TEXTBOOK_NAME_MAX_LENGTH);
        String unitName = normalizeRecordText(body.getUnitName(), UNIT_NAME_MAX_LENGTH);
        String lessonTitle = normalizeRecordText(body.getLessonTitle(), LESSON_TITLE_MAX_LENGTH);
        int totalCount = normalizeTotalCount(body.getTotalCount());
        List<SnapshotSentenceDTO> sentences = normalizeSentences(body.getSentences(), totalCount);
        int totalScore = averageScore(sentences);
        return new NormalizedRecord(body.getLessonId(), textbookName, unitName, lessonTitle,
                totalCount, totalScore, sentences);
    }

    private String normalizeRecordText(String value, int maxLength) {
        String text = trim(value);
        if (text.isEmpty() || text.length() > maxLength) {
            throw TextbookErrorCode.LESSON_CONTENT_INVALID.toException();
        }
        return text;
    }

    private int normalizeTotalCount(Integer totalCount) {
        if (totalCount == null || totalCount < MIN_TOTAL_COUNT || totalCount > MAX_TOTAL_COUNT) {
            throw TextbookErrorCode.LESSON_CONTENT_INVALID.toException();
        }
        return totalCount;
    }

    private List<SnapshotSentenceDTO> normalizeSentences(List<SnapshotSentenceDTO> sentences, int totalCount) {
        if (sentences == null || sentences.isEmpty() || sentences.size() > totalCount) {
            throw TextbookErrorCode.LESSON_CONTENT_INVALID.toException();
        }
        List<SnapshotSentenceDTO> normalized = new ArrayList<>(sentences.size());
        Set<Integer> sequences = new HashSet<>();
        for (SnapshotSentenceDTO sentence : sentences) {
            normalized.add(normalizeSentence(sentence, totalCount, sequences));
        }
        return List.copyOf(normalized);
    }

    private SnapshotSentenceDTO normalizeSentence(SnapshotSentenceDTO input, int totalCount,
                                                  Set<Integer> sequences) {
        if (input == null) {
            throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
        }
        Integer seq = input.getSeq();
        if (seq == null || seq < 1 || seq > totalCount || !sequences.add(seq)) {
            throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
        }
        String text = trim(input.getText());
        if (text.isEmpty() || text.length() > SENTENCE_MAX_LENGTH) {
            throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
        }
        Integer score = input.getScore();
        if (score == null || score < MIN_SCORE || score > MAX_SCORE) {
            throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
        }
        SnapshotSentenceDTO sentence = new SnapshotSentenceDTO();
        sentence.setSeq(seq);
        sentence.setText(text);
        sentence.setScore(score);
        sentence.setErrorWords(normalizeErrorWords(input.getErrorWords()));
        return sentence;
    }

    private List<WordIssueDTO> normalizeErrorWords(List<WordIssueDTO> errorWords) {
        if (errorWords == null) {
            return List.of();
        }
        List<WordIssueDTO> normalized = new ArrayList<>(errorWords.size());
        for (WordIssueDTO errorWord : errorWords) {
            if (errorWord == null) {
                throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
            }
            String word = trim(errorWord.getWord());
            String type = trim(errorWord.getType());
            if (word.isEmpty() || word.length() > WORD_MAX_LENGTH || !isErrorType(type)) {
                throw TextbookErrorCode.LESSON_SENTENCE_INVALID.toException();
            }
            WordIssueDTO issue = new WordIssueDTO();
            issue.setWord(word);
            issue.setType(type);
            normalized.add(issue);
        }
        return normalized;
    }

    /**
     * 整篇总分 = 已练句子得分的算术平均，四舍五入取整并收敛到 0~100。
     */
    private int averageScore(List<SnapshotSentenceDTO> sentences) {
        long sum = sentences.stream().mapToLong(SnapshotSentenceDTO::getScore).sum();
        int average = BigDecimal.valueOf(sum)
                .divide(BigDecimal.valueOf(sentences.size()), 0, RoundingMode.HALF_UP)
                .intValue();
        return Math.max(MIN_SCORE, Math.min(MAX_SCORE, average));
    }

    private List<SnapshotSentenceDTO> parseSnapshot(String snapshot) {
        if (snapshot == null || snapshot.isBlank()) {
            return List.of();
        }
        try {
            List<SnapshotSentenceDTO> sentences = JSON.parseArray(snapshot, SnapshotSentenceDTO.class);
            return sentences == null ? List.of() : sentences;
        }
        catch (RuntimeException e) {
            return List.of();
        }
    }

    private static boolean isErrorType(String type) {
        return IssueType.MISREAD.name().equals(type)
                || IssueType.MISSING.name().equals(type)
                || IssueType.EXTRA.name().equals(type);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * 规范化后的记录内容。
     */
    private record NormalizedRecord(Long lessonId, String textbookName, String unitName, String lessonTitle,
                                    int totalCount, int totalScore, List<SnapshotSentenceDTO> sentences) {
    }
}
