package cn.fish.cloud.classbuddy.core.textbook.impl;

import cn.fish.cloud.classbuddy.core.errorcode.TextbookErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.core.lesson.support.LessonConverter;
import cn.fish.cloud.classbuddy.core.textbook.TextbookCoreService;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDTO;
import cn.fish.cloud.classbuddy.core.textbook.entity.TextbookDetailDTO;
import cn.fish.cloud.classbuddy.core.textbook.support.TextbookConverter;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.LessonSentenceDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity.LessonEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 课本核心服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TextbookCoreServiceImpl implements TextbookCoreService {

    private static final int MIN_GRADE = 1;

    private static final int MAX_GRADE = 6;

    private static final int MIN_SEMESTER = 1;

    private static final int MAX_SEMESTER = 2;

    private static final String[] GRADE_NAMES = {"", "一年级", "二年级", "三年级", "四年级", "五年级", "六年级"};

    private final TextbookDb textbookDb;

    private final LessonDb lessonDb;

    private final LessonSentenceDb lessonSentenceDb;

    private final ClassTextbookDb classTextbookDb;

    private final FileCoreService fileCoreService;

    private final TransactionTemplate transactionTemplate;

    @Override
    public List<TextbookDTO> listForStudent(Integer grade) {
        validateGradeFilter(grade);
        LessonStats stats = loadStats();
        return textbookDb.queryAll().stream()
                .filter(textbook -> grade == null || grade.equals(textbook.getGrade()))
                .map(textbook -> TextbookConverter.toDto(textbook, stats.unitCount(textbook.getId()),
                        stats.lessonCount(textbook.getId())))
                .toList();
    }

    @Override
    public TextbookDetailDTO detail(Long id) {
        TextbookEntity textbook = requireTextbook(id);
        List<LessonSummaryDTO> lessons = lessonDb.queryByTextbook(id).stream()
                .map(LessonConverter::toSummary)
                .toList();
        int unitCount = (int) lessons.stream()
                .map(LessonSummaryDTO::getUnitSort)
                .filter(Objects::nonNull)
                .distinct()
                .count();
        return TextbookConverter.toDetailDto(textbook, unitCount, lessons.size(), lessons);
    }

    @Override
    public List<TextbookDTO> adminList() {
        LessonStats stats = loadStats();
        return textbookDb.queryAll().stream()
                .map(textbook -> TextbookConverter.toDto(textbook, stats.unitCount(textbook.getId()),
                        stats.lessonCount(textbook.getId())))
                .toList();
    }

    @Override
    public TextbookDTO create(Integer grade, Integer semester) {
        validateGradeSemester(grade, semester);
        return transactionTemplate.execute(status -> {
            if (textbookDb.queryByGradeSemester(grade, semester) != null) {
                throw TextbookErrorCode.TEXTBOOK_EXISTS.toException();
            }
            TextbookEntity entity = new TextbookEntity();
            entity.setGrade(grade);
            entity.setSemester(semester);
            entity.setName(buildName(grade, semester));
            try {
                textbookDb.add(entity);
            }
            catch (DuplicateKeyException e) {
                throw TextbookErrorCode.TEXTBOOK_EXISTS.toException();
            }
            return TextbookConverter.toDto(entity, 0, 0);
        });
    }

    @Override
    public TextbookDTO update(Long id, Integer grade, Integer semester) {
        return transactionTemplate.execute(status -> {
            TextbookEntity entity = requireTextbook(id);
            validateGradeSemester(grade, semester);
            boolean combinationChanged = !Objects.equals(entity.getGrade(), grade)
                    || !Objects.equals(entity.getSemester(), semester);
            if (combinationChanged && textbookDb.queryByGradeSemester(grade, semester) != null) {
                throw TextbookErrorCode.TEXTBOOK_EXISTS.toException();
            }
            entity.setGrade(grade);
            entity.setSemester(semester);
            entity.setName(buildName(grade, semester));
            try {
                if (textbookDb.update(entity) == 0) {
                    throw TextbookErrorCode.TEXTBOOK_NOT_FOUND.toException();
                }
            }
            catch (DuplicateKeyException e) {
                throw TextbookErrorCode.TEXTBOOK_EXISTS.toException();
            }
            LessonStats stats = loadStats();
            return TextbookConverter.toDto(entity, stats.unitCount(id), stats.lessonCount(id));
        });
    }

    @Override
    public void remove(Long id) {
        List<String> audioFileIds = transactionTemplate.execute(status -> {
            requireTextbook(id);
            List<String> fileIds = new ArrayList<>();
            for (LessonEntity lesson : lessonDb.queryByTextbook(id)) {
                lessonSentenceDb.removeByLesson(lesson.getId());
                if (lesson.getAudioFileId() != null && !lesson.getAudioFileId().isBlank()) {
                    fileIds.add(lesson.getAudioFileId());
                }
            }
            lessonDb.removeByTextbook(id);
            classTextbookDb.removeByTextbook(id);
            if (textbookDb.remove(id) == 0) {
                throw TextbookErrorCode.TEXTBOOK_NOT_FOUND.toException();
            }
            return fileIds;
        });
        if (audioFileIds != null) {
            audioFileIds.forEach(this::deleteAudioQuietly);
        }
    }

    /**
     * 查询并校验课本存在。
     */
    private TextbookEntity requireTextbook(Long id) {
        TextbookEntity entity = id == null ? null : textbookDb.queryById(id);
        if (entity == null) {
            throw TextbookErrorCode.TEXTBOOK_NOT_FOUND.toException();
        }
        return entity;
    }

    private void validateGradeFilter(Integer grade) {
        if (grade != null && (grade < MIN_GRADE || grade > MAX_GRADE)) {
            throw TextbookErrorCode.TEXTBOOK_GRADE_OR_SEMESTER_INVALID.toException();
        }
    }

    private void validateGradeSemester(Integer grade, Integer semester) {
        if (grade == null || semester == null
                || grade < MIN_GRADE || grade > MAX_GRADE
                || semester < MIN_SEMESTER || semester > MAX_SEMESTER) {
            throw TextbookErrorCode.TEXTBOOK_GRADE_OR_SEMESTER_INVALID.toException();
        }
    }

    private String buildName(int grade, int semester) {
        return GRADE_NAMES[grade] + (semester == MIN_SEMESTER ? "上册" : "下册");
    }

    /**
     * 统计每个课本的单元数与课文数；一次查询全部未删除课文后在内存分组。
     */
    private LessonStats loadStats() {
        Map<Long, Integer> lessonCounts = new HashMap<>();
        Map<Long, Set<Integer>> unitSorts = new HashMap<>();
        for (LessonEntity lesson : lessonDb.queryAllActive()) {
            Long textbookId = lesson.getTextbookId();
            if (textbookId == null) {
                continue;
            }
            lessonCounts.merge(textbookId, 1, Integer::sum);
            if (lesson.getUnitSort() != null) {
                unitSorts.computeIfAbsent(textbookId, key -> new HashSet<>()).add(lesson.getUnitSort());
            }
        }
        Map<Long, Integer> unitCounts = new HashMap<>();
        unitSorts.forEach((textbookId, sorts) -> unitCounts.put(textbookId, sorts.size()));
        return new LessonStats(unitCounts, lessonCounts);
    }

    /**
     * 尽力删除示范音频文件；失败只记录日志，不影响课本删除结果。
     */
    private void deleteAudioQuietly(String fileId) {
        try {
            fileCoreService.delete(fileId);
        }
        catch (RuntimeException e) {
            log.warn("删除课本示范音频文件失败，fileId={}", fileId, e);
        }
    }

    /**
     * 课本统计结果。
     */
    private record LessonStats(Map<Long, Integer> unitCounts, Map<Long, Integer> lessonCounts) {

        int unitCount(Long textbookId) {
            return unitCounts.getOrDefault(textbookId, 0);
        }

        int lessonCount(Long textbookId) {
            return lessonCounts.getOrDefault(textbookId, 0);
        }
    }
}
