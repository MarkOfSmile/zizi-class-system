package cn.fish.cloud.classbuddy.core.assignment.impl;

import cn.fish.cloud.classbuddy.core.assignment.TeacherAssignmentCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentEditDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentLessonDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentPageDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionSelection;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSentenceDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.PublishAssignmentCommand;
import cn.fish.cloud.classbuddy.core.assignment.entity.UpdateAssignmentCommand;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentAccessSupport;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentSnapshotSupport;
import cn.fish.cloud.classbuddy.core.assignment.support.AssignmentTitleSupport;
import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.errorcode.ClassErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.content.LessonContentReader;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonAudioDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonPageDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSectionDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSentenceDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentSectionDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentTagDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentTagEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassTextbookEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.TextbookDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.textbook.entity.TextbookEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 老师班级作业核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class TeacherAssignmentCoreServiceImpl implements TeacherAssignmentCoreService {

    /** 默认分数线 */
    private static final int DEFAULT_SCORE_LINE = 60;

    /** 默认读有效次数 */
    private static final int DEFAULT_READ_VALID_COUNT = 1;

    /** 读有效次数下限 */
    private static final int MIN_READ_VALID_COUNT = 1;

    /** 读有效次数上限 */
    private static final int MAX_READ_VALID_COUNT = 10;

    /** 其它作业说明最大长度 */
    private static final int OTHER_DESCRIPTION_MAX_LENGTH = 500;

    /** 统计标签数量上限 */
    private static final int TAG_MAX_COUNT = 5;

    /** 单个统计标签最大长度 */
    private static final int TAG_MAX_LENGTH = 10;

    /** 作业名称最大长度 */
    private static final int TITLE_MAX_LENGTH = 50;

    /** 可选课文排序：年级、册次、课本、单元、课文 */
    private static final Comparator<LessonSummaryDTO> LESSON_ORDER = Comparator
            .comparing(LessonSummaryDTO::getGrade, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(LessonSummaryDTO::getSemester, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(LessonSummaryDTO::getTextbookId, Comparator.nullsLast(Long::compareTo))
            .thenComparing(LessonSummaryDTO::getTextbookName, Comparator.nullsLast(String::compareTo))
            .thenComparing(LessonSummaryDTO::getUnitSort, Comparator.nullsLast(Integer::compareTo))
            .thenComparing(LessonSummaryDTO::getUnitName, Comparator.nullsLast(String::compareTo))
            .thenComparing(LessonSummaryDTO::getLessonId, Comparator.nullsLast(Long::compareTo));

    private final AssignmentDb assignmentDb;

    private final AssignmentClassDb assignmentClassDb;

    private final AssignmentSectionDb assignmentSectionDb;

    private final AssignmentTagDb assignmentTagDb;

    private final AssignmentAccessSupport assignmentAccessSupport;

    private final AssignmentSnapshotSupport assignmentSnapshotSupport;

    private final ClassTextbookDb classTextbookDb;

    private final TextbookDb textbookDb;

    private final LessonContentReader lessonContentReader;

    private final FileCoreService fileCoreService;

    private final TransactionTemplate transactionTemplate;

    private final Clock clock;

    @Override
    public AssignmentEditDTO publish(Long teacherId, PublishAssignmentCommand command) {
        PublishAssignmentCommand body = command == null ? new PublishAssignmentCommand() : command;
        List<ClassEntity> classes = requireOwnedClasses(teacherId, body.getClassIds());
        AssignmentSettings settings = normalizeSettings(body.getReadScoreLine(), body.getReadValidCount(),
                body.getReciteScoreLine(), body.getOtherDescription(), body.getOtherTags(), body.getDueAt());
        LocalDateTime now = LocalDateTime.now(clock);
        String title = resolveTitle(teacherId, body.getTitle(), now.toLocalDate());
        List<AssignmentSectionSelection> selections = body.getSections();
        return transactionTemplate.execute(status -> {
            AssignmentEntity assignment = new AssignmentEntity();
            assignment.setTeacherId(teacherId);
            assignment.setTitle(title);
            assignment.setReadScoreLine(settings.readScoreLine());
            assignment.setReadValidCount(settings.readValidCount());
            assignment.setReciteScoreLine(settings.reciteScoreLine());
            assignment.setOtherDescription(settings.otherDescription());
            assignment.setDueAt(settings.dueAt());
            assignment.setPublishedAt(now);
            assignmentDb.add(assignment);
            for (ClassEntity clazz : classes) {
                AssignmentClassEntity target = new AssignmentClassEntity();
                target.setAssignmentId(assignment.getId());
                target.setClassId(clazz.getId());
                assignmentClassDb.add(target);
            }
            List<AssignmentSectionEntity> sections =
                    assignmentSnapshotSupport.buildForPublish(assignment.getId(), selections);
            if (!sections.isEmpty()) {
                assignmentSectionDb.addBatch(sections);
            }
            addTags(assignment.getId(), settings.otherTags());
            return toEditDto(assignment);
        });
    }

    @Override
    public AssignmentEditDTO update(Long teacherId, Long assignmentId, UpdateAssignmentCommand command) {
        AssignmentEntity assignment = assignmentAccessSupport.requireOwnedAssignment(teacherId, assignmentId);
        UpdateAssignmentCommand body = command == null ? new UpdateAssignmentCommand() : command;
        AssignmentSettings settings = normalizeSettings(body.getReadScoreLine(), body.getReadValidCount(),
                body.getReciteScoreLine(), body.getOtherDescription(), body.getOtherTags(), body.getDueAt());
        return transactionTemplate.execute(status -> {
            assignmentSnapshotSupport.applyUpdate(assignment.getId(), body.getSections());
            assignment.setReadScoreLine(settings.readScoreLine());
            assignment.setReadValidCount(settings.readValidCount());
            assignment.setReciteScoreLine(settings.reciteScoreLine());
            assignment.setOtherDescription(settings.otherDescription());
            assignment.setDueAt(settings.dueAt());
            if (assignmentDb.update(assignment) == 0) {
                throw AssignmentErrorCode.ASSIGNMENT_NOT_FOUND.toException();
            }
            assignmentTagDb.removeByAssignment(assignment.getId());
            addTags(assignment.getId(), settings.otherTags());
            return toEditDto(assignment);
        });
    }

    @Override
    public AssignmentEditDTO detailForEdit(Long teacherId, Long assignmentId) {
        return toEditDto(assignmentAccessSupport.requireOwnedAssignment(teacherId, assignmentId));
    }

    @Override
    public List<LessonSummaryDTO> listLessons(Long teacherId, List<Long> classIds) {
        List<LessonSummaryDTO> all = new ArrayList<>(lessonContentReader.listLessons());
        List<LessonSummaryDTO> visible = filterLessonsByClassTextbooks(teacherId, classIds, all);
        visible.sort(LESSON_ORDER);
        return visible;
    }

    /**
     * 按目标班级已导入的课本过滤可选课文；未传班级时返回全部可选课文。
     */
    private List<LessonSummaryDTO> filterLessonsByClassTextbooks(Long teacherId, List<Long> classIds,
                                                                 List<LessonSummaryDTO> summaries) {
        if (classIds == null || classIds.isEmpty()) {
            return summaries;
        }
        LinkedHashSet<Long> distinctClassIds = new LinkedHashSet<>();
        for (Long classId : classIds) {
            if (classId == null) {
                throw ClassErrorCode.CLASS_NOT_FOUND.toException();
            }
            distinctClassIds.add(classId);
        }
        for (Long classId : distinctClassIds) {
            assignmentAccessSupport.requireOwnedClass(teacherId, classId);
        }
        List<ClassTextbookEntity> relations =
                classTextbookDb.queryByClassIds(new ArrayList<>(distinctClassIds));
        if (relations.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> allowedTextbookIds = new HashSet<>();
        for (ClassTextbookEntity relation : relations) {
            if (relation != null && relation.getTextbookId() != null) {
                allowedTextbookIds.add(relation.getTextbookId());
            }
        }
        Set<String> allowedTextbookNames = new HashSet<>();
        for (TextbookEntity textbook : textbookDb.queryByIds(new ArrayList<>(allowedTextbookIds))) {
            if (textbook != null && textbook.getName() != null) {
                allowedTextbookNames.add(textbook.getName());
            }
        }
        List<LessonSummaryDTO> result = new ArrayList<>();
        for (LessonSummaryDTO summary : summaries) {
            if (summary == null) {
                continue;
            }
            boolean visible = summary.getTextbookId() != null
                    ? allowedTextbookIds.contains(summary.getTextbookId())
                    : allowedTextbookNames.contains(summary.getTextbookName());
            if (visible) {
                result.add(summary);
            }
        }
        return result;
    }

    @Override
    public AssignmentLessonDTO lessonContent(Long lessonId) {
        LessonContentDTO content = lessonContentReader.getLesson(lessonId);
        AssignmentLessonDTO lesson = new AssignmentLessonDTO();
        lesson.setLessonId(content.getLessonId());
        lesson.setTextbookName(content.getTextbookName());
        lesson.setUnitName(content.getUnitName());
        lesson.setLessonTitle(content.getLessonTitle());
        for (LessonPageDTO page : safeList(content.getPages())) {
            if (page == null) {
                continue;
            }
            String pageImageUrl = signOrNull(page.getImageFileId(), page.getImageContentType());
            AssignmentPageDTO pageDto = new AssignmentPageDTO();
            pageDto.setPageNo(page.getPageNo());
            pageDto.setPageImageUrl(pageImageUrl);
            pageDto.setPageImageWidth(page.getImageWidth());
            pageDto.setPageImageHeight(page.getImageHeight());
            for (LessonSectionDTO section : safeList(page.getSections())) {
                if (section != null) {
                    pageDto.getSections().add(toContentSectionDto(content, page, section, pageImageUrl));
                }
            }
            lesson.getPages().add(pageDto);
        }
        return lesson;
    }

    /**
     * 校验并去重目标班级，每个班级必须是当前老师创建。
     */
    private List<ClassEntity> requireOwnedClasses(Long teacherId, List<Long> classIds) {
        if (classIds == null || classIds.isEmpty()) {
            throw ClassErrorCode.CLASS_NOT_FOUND.toException();
        }
        LinkedHashSet<Long> distinct = new LinkedHashSet<>();
        for (Long classId : classIds) {
            if (classId == null) {
                throw ClassErrorCode.CLASS_NOT_FOUND.toException();
            }
            distinct.add(classId);
        }
        List<ClassEntity> classes = new ArrayList<>(distinct.size());
        for (Long classId : distinct) {
            classes.add(assignmentAccessSupport.requireOwnedClass(teacherId, classId));
        }
        return classes;
    }

    /**
     * 归一化读背指标、其它说明/标签与截止时间。
     */
    private AssignmentSettings normalizeSettings(Integer readScoreLine, Integer readValidCount,
                                                 Integer reciteScoreLine, String otherDescription,
                                                 List<String> otherTags, LocalDateTime dueAt) {
        int readLine = scoreLine(readScoreLine);
        int validCount = readValidCount == null ? DEFAULT_READ_VALID_COUNT : readValidCount;
        if (validCount < MIN_READ_VALID_COUNT || validCount > MAX_READ_VALID_COUNT) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
        int reciteLine = scoreLine(reciteScoreLine);
        String description = otherDescription == null ? "" : otherDescription.trim();
        if (description.length() > OTHER_DESCRIPTION_MAX_LENGTH) {
            throw AssignmentErrorCode.ASSIGNMENT_OTHER_DESCRIPTION_INVALID.toException();
        }
        List<String> tags = normalizeTags(otherTags);
        if (dueAt == null) {
            throw AssignmentErrorCode.ASSIGNMENT_DUE_INVALID.toException();
        }
        return new AssignmentSettings(readLine, validCount, reciteLine, description, tags, dueAt);
    }

    /**
     * 分数线归一化：默认 60，范围 0~100。
     */
    private int scoreLine(Integer value) {
        int scoreLine = value == null ? DEFAULT_SCORE_LINE : value;
        if (scoreLine < 0 || scoreLine > 100) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
        return scoreLine;
    }

    /**
     * 标签去空白、去重并校验数量与长度。
     */
    private List<String> normalizeTags(List<String> otherTags) {
        if (otherTags == null) {
            return List.of();
        }
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        for (String tag : otherTags) {
            if (tag == null) {
                continue;
            }
            String text = tag.trim();
            if (text.isEmpty()) {
                continue;
            }
            if (text.length() > TAG_MAX_LENGTH) {
                throw AssignmentErrorCode.ASSIGNMENT_TAG_INVALID.toException();
            }
            tags.add(text);
        }
        if (tags.size() > TAG_MAX_COUNT) {
            throw AssignmentErrorCode.ASSIGNMENT_TAG_INVALID.toException();
        }
        return new ArrayList<>(tags);
    }

    /**
     * 作业名称：显式名称优先，否则按老师当天已有作业命名。
     */
    private String resolveTitle(Long teacherId, String title, LocalDate publishedDate) {
        if (title != null && !title.trim().isEmpty()) {
            String text = title.trim();
            if (text.length() > TITLE_MAX_LENGTH) {
                throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
            }
            return text;
        }
        List<String> existing = assignmentDb.queryByTeacherPublishedBetween(teacherId,
                        publishedDate.atStartOfDay(), publishedDate.plusDays(1).atStartOfDay())
                .stream().map(AssignmentEntity::getTitle).toList();
        return AssignmentTitleSupport.nextTitle(publishedDate, existing);
    }

    /**
     * 写入统计标签，sort 从 1 连续。
     */
    private void addTags(Long assignmentId, List<String> tags) {
        for (int i = 0; i < tags.size(); i++) {
            AssignmentTagEntity tag = new AssignmentTagEntity();
            tag.setAssignmentId(assignmentId);
            tag.setName(tags.get(i));
            tag.setSort(i + 1);
            assignmentTagDb.add(tag);
        }
    }

    /**
     * 作业实体转编辑详情，并生成页图/音频签名直链。
     */
    private AssignmentEditDTO toEditDto(AssignmentEntity assignment) {
        AssignmentEditDTO dto = new AssignmentEditDTO();
        dto.setId(assignment.getId());
        dto.setTitle(assignment.getTitle());
        dto.setReadScoreLine(assignment.getReadScoreLine());
        dto.setReadValidCount(assignment.getReadValidCount());
        dto.setReciteScoreLine(assignment.getReciteScoreLine());
        dto.setOtherDescription(assignment.getOtherDescription());
        dto.setDueAt(assignment.getDueAt());
        dto.setPublishedAt(assignment.getPublishedAt());
        for (ClassEntity clazz : assignmentAccessSupport.listTargetClasses(assignment.getId())) {
            dto.getClassIds().add(clazz.getId());
            dto.getClassNames().add(clazz.getName());
        }
        for (AssignmentTagEntity tag : assignmentTagDb.queryByAssignment(assignment.getId())) {
            dto.getOtherTags().add(tag.getName());
        }
        List<AssignmentSectionDTO> sections = new ArrayList<>();
        for (AssignmentSectionEntity entity : assignmentSectionDb.queryByAssignment(assignment.getId())) {
            String pageImageUrl = signOrNull(entity.getPageImageFileId(), entity.getPageImageContentType());
            String audioUrl = signOrNull(entity.getAudioFileId(), entity.getAudioContentType());
            sections.add(assignmentSnapshotSupport.toDto(entity, pageImageUrl, audioUrl));
        }
        dto.setSections(sections);
        dto.setLessons(assignmentSnapshotSupport.groupLessons(sections));
        return dto;
    }

    /**
     * 教材内容板块转浏览用业务对象，读背开关关闭。
     */
    private AssignmentSectionDTO toContentSectionDto(LessonContentDTO content, LessonPageDTO page,
                                                     LessonSectionDTO section, String pageImageUrl) {
        AssignmentSectionDTO dto = new AssignmentSectionDTO();
        dto.setSourceLessonId(content.getLessonId());
        dto.setSourcePageId(page.getPageId());
        dto.setSourceSectionId(section.getSectionId());
        dto.setSort(section.getSort());
        dto.setPageNo(page.getPageNo());
        dto.setSectionCode(section.getCode());
        dto.setSectionTitle(section.getTitle());
        dto.setTextbookName(content.getTextbookName());
        dto.setUnitName(content.getUnitName());
        dto.setLessonTitle(content.getLessonTitle());
        dto.setBoxX(section.getBoxX());
        dto.setBoxY(section.getBoxY());
        dto.setBoxW(section.getBoxW());
        dto.setBoxH(section.getBoxH());
        dto.setReadEnabled(false);
        dto.setReciteEnabled(false);
        dto.setText(section.getText());
        for (LessonSentenceDTO sentence : safeList(section.getSentences())) {
            if (sentence != null) {
                dto.getSentences().add(toSentenceDto(sentence));
            }
        }
        dto.setSentenceCount(dto.getSentences().size());
        dto.setHasSentenceTiming(section.isHasSentenceTiming());
        LessonAudioDTO audio = section.getAudio();
        boolean hasAudio = audio != null && audio.getFileId() != null && !audio.getFileId().isBlank();
        dto.setHasAudio(hasAudio);
        dto.setAudioUrl(hasAudio ? signOrNull(audio.getFileId(), audio.getContentType()) : null);
        dto.setAudioDurationMs(audio == null ? null : audio.getDurationMs());
        dto.setPageImageUrl(pageImageUrl);
        dto.setPageImageWidth(page.getImageWidth());
        dto.setPageImageHeight(page.getImageHeight());
        return dto;
    }

    /**
     * 教材句子转作业句子业务对象。
     */
    private AssignmentSentenceDTO toSentenceDto(LessonSentenceDTO sentence) {
        AssignmentSentenceDTO dto = new AssignmentSentenceDTO();
        dto.setSeq(sentence.getSeq());
        dto.setLineNo(sentence.getLineNo());
        dto.setRoleName(sentence.getRoleName());
        dto.setText(sentence.getText());
        dto.setStartMs(sentence.getStartMs());
        dto.setEndMs(sentence.getEndMs());
        return dto;
    }

    /**
     * 生成签名直链；无文件返回 null。
     */
    private String signOrNull(String fileId, String contentType) {
        if (fileId == null || fileId.isBlank()) {
            return null;
        }
        return fileCoreService.signDownload(fileId, contentType).url();
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    /**
     * 归一化后的作业发布/修改参数。
     */
    private record AssignmentSettings(int readScoreLine, int readValidCount, int reciteScoreLine,
                                      String otherDescription, List<String> otherTags, LocalDateTime dueAt) {
    }
}
