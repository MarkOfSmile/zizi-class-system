package cn.fish.cloud.classbuddy.core.assignment.support;

import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentLessonDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentPageDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSectionSelection;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentSentenceDTO;
import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.lesson.content.LessonContentReader;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonAudioDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonPageDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSectionDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSentenceDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentSectionDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentSectionEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 作业板块快照支持：校验选择、读取教材内容、复制页图/音频并生成快照实体。
 *
 * <p>发布时按内容顺序冻结页图、框、文字、句子与音频元数据；修改时按来源板块复用已有快照，
 * 新增板块复制文件，未再选中的板块逻辑删除。复制或校验失败整单失败，
 * 已复制文件在事务回滚时补偿删除。</p>
 */
@Component
@RequiredArgsConstructor
public class AssignmentSnapshotSupport {

    /** 单次作业课文上限 */
    private static final int LESSON_LIMIT = 20;

    private final LessonContentReader lessonContentReader;

    private final FileCoreService fileCoreService;

    private final AssignmentSectionDb assignmentSectionDb;

    /**
     * 构建发布作业的板块快照。
     *
     * @param assignmentId 作业 id
     * @param selections   选中的教材板块
     * @return 板块快照实体（sort 从 1 连续）
     */
    public List<AssignmentSectionEntity> buildForPublish(Long assignmentId,
                                                          List<AssignmentSectionSelection> selections) {
        List<ResolvedSection> resolved = resolveSelections(selections);
        CopyContext context = new CopyContext();
        try {
            List<AssignmentSectionEntity> entities = new ArrayList<>(resolved.size());
            int sort = 1;
            for (ResolvedSection item : resolved) {
                entities.add(buildEntity(assignmentId, item, sort, context));
                sort++;
            }
            registerRollbackCleanup(context.createdFileIds);
            return entities;
        }
        catch (RuntimeException ignored) {
            deleteQuietly(context.createdFileIds);
            throw contentUnavailable();
        }
    }

    /**
     * 应用作业修改：保留的板块更新读背开关与顺序，新增板块复制快照，未再选中的板块逻辑删除。
     *
     * @param assignmentId 作业 id
     * @param selections   选中的教材板块
     */
    public void applyUpdate(Long assignmentId, List<AssignmentSectionSelection> selections) {
        List<ResolvedSection> resolved = resolveSelections(selections);
        List<AssignmentSectionEntity> current = assignmentSectionDb.queryByAssignment(assignmentId);
        Map<Long, AssignmentSectionEntity> existingBySection = indexBySourceSection(current);
        CopyContext context = new CopyContext();
        List<AssignmentSectionEntity> added;
        List<AssignmentSectionEntity> retained;
        try {
            added = buildNewSections(assignmentId, resolved, existingBySection, context);
            retained = resolveRetained(resolved, existingBySection, context);
        }
        catch (RuntimeException ignored) {
            deleteQuietly(context.createdFileIds);
            throw contentUnavailable();
        }
        registerRollbackCleanup(context.createdFileIds);
        moveToNegativeSort(retained);
        removeUnselected(current, retained);
        if (!added.isEmpty()) {
            assignmentSectionDb.addBatch(added);
        }
        finalizeSort(retained);
    }

    /**
     * 快照实体转业务对象；签名直链由调用方生成。
     *
     * @param entity       快照实体
     * @param pageImageUrl 页图签名直链
     * @param audioUrl     音频签名直链
     * @return 板块业务对象；入参为空时返回 null
     */
    public AssignmentSectionDTO toDto(AssignmentSectionEntity entity, String pageImageUrl, String audioUrl) {
        if (entity == null) {
            return null;
        }
        AssignmentSectionDTO dto = new AssignmentSectionDTO();
        dto.setId(entity.getId());
        dto.setSourceLessonId(entity.getSourceLessonId());
        dto.setSourcePageId(entity.getSourcePageId());
        dto.setSourceSectionId(entity.getSourceSectionId());
        dto.setSort(intValue(entity.getSort()));
        dto.setPageNo(intValue(entity.getPageNo()));
        dto.setSectionCode(entity.getSectionCode());
        dto.setSectionTitle(entity.getSectionTitle());
        dto.setTextbookName(entity.getTextbookName());
        dto.setUnitName(entity.getUnitName());
        dto.setLessonTitle(entity.getLessonTitle());
        dto.setBoxX(doubleValue(entity.getBoxX()));
        dto.setBoxY(doubleValue(entity.getBoxY()));
        dto.setBoxW(doubleValue(entity.getBoxW()));
        dto.setBoxH(doubleValue(entity.getBoxH()));
        dto.setReadEnabled(entity.getReadEnabled() != null && entity.getReadEnabled() == 1);
        dto.setReciteEnabled(entity.getReciteEnabled() != null && entity.getReciteEnabled() == 1);
        dto.setText(entity.getTextSnapshot());
        List<AssignmentSentenceDTO> sentences = parseSentences(entity.getSentenceSnapshot());
        dto.setSentences(sentences);
        dto.setSentenceCount(sentences.size());
        dto.setHasSentenceTiming(hasSentenceTiming(sentences));
        dto.setHasAudio(entity.getAudioFileId() != null && !entity.getAudioFileId().isBlank());
        dto.setAudioUrl(audioUrl);
        dto.setAudioDurationMs(entity.getAudioDurationMs());
        dto.setPageImageUrl(pageImageUrl);
        dto.setPageImageWidth(entity.getPageImageWidth());
        dto.setPageImageHeight(entity.getPageImageHeight());
        return dto;
    }

    /**
     * 把平铺板块按课文、页分组，保持传入顺序。
     *
     * @param sections 板块业务对象（按作业内顺序）
     * @return 按课文分组的结果
     */
    public List<AssignmentLessonDTO> groupLessons(List<AssignmentSectionDTO> sections) {
        Map<Long, AssignmentLessonDTO> lessonById = new LinkedHashMap<>();
        Map<Long, Map<Integer, AssignmentPageDTO>> pageByLesson = new HashMap<>();
        if (sections == null) {
            return List.of();
        }
        for (AssignmentSectionDTO section : sections) {
            if (section == null) {
                continue;
            }
            AssignmentLessonDTO lesson = lessonById.computeIfAbsent(section.getSourceLessonId(),
                    key -> newLesson(section));
            Map<Integer, AssignmentPageDTO> pages = pageByLesson.computeIfAbsent(section.getSourceLessonId(),
                    key -> new LinkedHashMap<>());
            AssignmentPageDTO page = pages.get(section.getPageNo());
            if (page == null) {
                page = newPage(section);
                pages.put(section.getPageNo(), page);
                lesson.getPages().add(page);
            }
            page.getSections().add(section);
        }
        return new ArrayList<>(lessonById.values());
    }

    /**
     * 校验选择并读取教材内容，按内容页/板块顺序展开。
     */
    private List<ResolvedSection> resolveSelections(List<AssignmentSectionSelection> selections) {
        if (selections == null || selections.isEmpty()) {
            throw AssignmentErrorCode.ASSIGNMENT_SECTION_REQUIRED.toException();
        }
        Set<Long> sectionIds = new HashSet<>();
        Set<Long> lessonIds = new LinkedHashSet<>();
        Map<Long, AssignmentSectionSelection> selectionBySection = new HashMap<>();
        boolean taskSelected = false;
        for (AssignmentSectionSelection selection : selections) {
            if (selection == null || selection.getLessonId() == null || selection.getPageId() == null
                    || selection.getSectionId() == null) {
                throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
            }
            if (!sectionIds.add(selection.getSectionId())) {
                throw AssignmentErrorCode.ASSIGNMENT_SECTION_DUPLICATE.toException();
            }
            selectionBySection.put(selection.getSectionId(), selection);
            lessonIds.add(selection.getLessonId());
            taskSelected = taskSelected || selection.isRead() || selection.isRecite();
        }
        if (!taskSelected) {
            throw AssignmentErrorCode.ASSIGNMENT_SECTION_REQUIRED.toException();
        }
        if (lessonIds.size() > LESSON_LIMIT) {
            throw AssignmentErrorCode.ASSIGNMENT_LESSON_LIMIT.toException();
        }
        List<ResolvedSection> resolved = new ArrayList<>();
        for (Long lessonId : lessonIds) {
            LessonContentDTO lesson = lessonContentReader.getLesson(lessonId);
            for (LessonPageDTO page : safeList(lesson.getPages())) {
                for (LessonSectionDTO section : safeList(page.getSections())) {
                    AssignmentSectionSelection selection = section == null ? null
                            : selectionBySection.get(section.getSectionId());
                    if (selection == null) {
                        continue;
                    }
                    validateSelection(selection, page, section);
                    resolved.add(new ResolvedSection(lesson, page, section, selection));
                }
            }
        }
        if (resolved.size() != selectionBySection.size()) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
        return resolved;
    }

    /**
     * 校验板块属于所选课文页且带文字。
     */
    private void validateSelection(AssignmentSectionSelection selection, LessonPageDTO page,
                                   LessonSectionDTO section) {
        if (!selection.getPageId().equals(page.getPageId())) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
        if (section.getText() == null || section.getText().trim().isEmpty()) {
            throw AssignmentErrorCode.ASSIGNMENT_PARAM_INVALID.toException();
        }
    }

    /**
     * 构建单个板块快照实体。
     */
    private AssignmentSectionEntity buildEntity(Long assignmentId, ResolvedSection item, int sort,
                                                CopyContext context) {
        LessonPageDTO page = item.page();
        LessonSectionDTO section = item.section();
        PageImageSnapshot image = copyPageImage(page, context);
        AudioSnapshot audio = copyAudio(section, context);
        AssignmentSectionEntity entity = new AssignmentSectionEntity();
        entity.setAssignmentId(assignmentId);
        entity.setSourceLessonId(item.lesson().getLessonId());
        entity.setSourcePageId(page.getPageId());
        entity.setSourceSectionId(section.getSectionId());
        entity.setSort(sort);
        entity.setTextbookName(emptyIfNull(item.lesson().getTextbookName()));
        entity.setUnitName(emptyIfNull(item.lesson().getUnitName()));
        entity.setLessonTitle(emptyIfNull(item.lesson().getLessonTitle()));
        entity.setPageNo(intValue(page.getPageNo()));
        entity.setSectionCode(emptyIfNull(section.getCode()));
        entity.setSectionTitle(emptyIfNull(section.getTitle()));
        entity.setBoxX(section.getBoxX());
        entity.setBoxY(section.getBoxY());
        entity.setBoxW(section.getBoxW());
        entity.setBoxH(section.getBoxH());
        entity.setPageImageFileId(image == null ? null : image.fileId());
        entity.setPageImageContentType(image == null ? null : image.contentType());
        entity.setPageImageSize(image == null ? null : image.size());
        entity.setPageImageWidth(image == null ? null : image.width());
        entity.setPageImageHeight(image == null ? null : image.height());
        entity.setAudioFileId(audio == null ? null : audio.fileId());
        entity.setAudioFileName(audio == null ? null : audio.fileName());
        entity.setAudioContentType(audio == null ? null : audio.contentType());
        entity.setAudioSize(audio == null ? null : audio.size());
        entity.setAudioDurationMs(audio == null ? null : audio.durationMs());
        entity.setTextSnapshot(section.getText() == null ? "" : section.getText());
        entity.setSentenceSnapshot(toSentenceJson(section.getSentences()));
        entity.setReadEnabled(item.selection().isRead() ? 1 : 0);
        entity.setReciteEnabled(item.selection().isRecite() ? 1 : 0);
        return entity;
    }

    /**
     * 按来源页复制页图，同一页只复制一次。
     */
    private PageImageSnapshot copyPageImage(LessonPageDTO page, CopyContext context) {
        if (context.pageImages.containsKey(page.getPageId())) {
            return context.pageImages.get(page.getPageId());
        }
        PageImageSnapshot snapshot = null;
        if (page.getImageFileId() != null && !page.getImageFileId().isBlank()) {
            String copiedId = fileCoreService.copy(page.getImageFileId());
            context.createdFileIds.add(copiedId);
            snapshot = new PageImageSnapshot(copiedId, page.getImageContentType(), page.getImageSize(),
                    page.getImageWidth(), page.getImageHeight());
        }
        context.pageImages.put(page.getPageId(), snapshot);
        return snapshot;
    }

    /**
     * 按音频文件 id 复制板块音频，同一文件只复制一次。
     */
    private AudioSnapshot copyAudio(LessonSectionDTO section, CopyContext context) {
        LessonAudioDTO audio = section.getAudio();
        if (audio == null || audio.getFileId() == null || audio.getFileId().isBlank()) {
            return null;
        }
        AudioSnapshot cached = context.audios.get(audio.getFileId());
        if (cached != null) {
            return cached;
        }
        String copiedId = fileCoreService.copy(audio.getFileId());
        context.createdFileIds.add(copiedId);
        AudioSnapshot snapshot = new AudioSnapshot(copiedId, audio.getFileName(), audio.getContentType(),
                audio.getSize(), audio.getDurationMs());
        context.audios.put(audio.getFileId(), snapshot);
        return snapshot;
    }

    /**
     * 为新增板块构建快照实体并复制页图/音频。
     */
    private List<AssignmentSectionEntity> buildNewSections(Long assignmentId, List<ResolvedSection> resolved,
                                                           Map<Long, AssignmentSectionEntity> existingBySection,
                                                           CopyContext context) {
        List<AssignmentSectionEntity> added = new ArrayList<>();
        for (int i = 0; i < resolved.size(); i++) {
            ResolvedSection item = resolved.get(i);
            if (!existingBySection.containsKey(item.section().getSectionId())) {
                added.add(buildEntity(assignmentId, item, i + 1, context));
            }
        }
        return added;
    }

    /**
     * 收集保留板块并更新读背开关、来源新增的音频与最终顺序。
     */
    private List<AssignmentSectionEntity> resolveRetained(List<ResolvedSection> resolved,
                                                          Map<Long, AssignmentSectionEntity> existingBySection,
                                                          CopyContext context) {
        List<AssignmentSectionEntity> retained = new ArrayList<>();
        for (int i = 0; i < resolved.size(); i++) {
            ResolvedSection item = resolved.get(i);
            AssignmentSectionSelection selection = item.selection();
            AssignmentSectionEntity existing = existingBySection.get(item.section().getSectionId());
            if (existing == null) {
                continue;
            }
            existing.setReadEnabled(selection.isRead() ? 1 : 0);
            existing.setReciteEnabled(selection.isRecite() ? 1 : 0);
            existing.setSort(i + 1);
            backfillAudio(existing, item.section(), context);
            retained.add(existing);
        }
        return retained;
    }

    /**
     * 快照缺少音频而来源板块已有音频时，复制音频并刷新句子时间轴。
     */
    private void backfillAudio(AssignmentSectionEntity existing, LessonSectionDTO section, CopyContext context) {
        if (existing.getAudioFileId() != null && !existing.getAudioFileId().isBlank()) {
            return;
        }
        AudioSnapshot audio = copyAudio(section, context);
        if (audio == null) {
            return;
        }
        existing.setAudioFileId(audio.fileId());
        existing.setAudioFileName(audio.fileName());
        existing.setAudioContentType(audio.contentType());
        existing.setAudioSize(audio.size());
        existing.setAudioDurationMs(audio.durationMs());
        existing.setSentenceSnapshot(toSentenceJson(section.getSentences()));
    }

    /**
     * 把保留板块统一写成负 sort，避免与唯一索引冲突。
     */
    private void moveToNegativeSort(List<AssignmentSectionEntity> retained) {
        if (retained.isEmpty()) {
            return;
        }
        for (int i = 0; i < retained.size(); i++) {
            retained.get(i).setSort(-(i + 1));
        }
        assignmentSectionDb.updateBatch(retained);
    }

    /**
     * 逻辑删除未保留的现有板块。
     */
    private void removeUnselected(List<AssignmentSectionEntity> current, List<AssignmentSectionEntity> retained) {
        Set<Long> retainedIds = new HashSet<>();
        for (AssignmentSectionEntity entity : retained) {
            retainedIds.add(entity.getId());
        }
        for (AssignmentSectionEntity entity : current) {
            if (!retainedIds.contains(entity.getId())) {
                assignmentSectionDb.remove(entity.getId());
            }
        }
    }

    /**
     * 保留板块写回最终正 sort。
     */
    private void finalizeSort(List<AssignmentSectionEntity> retained) {
        if (retained.isEmpty()) {
            return;
        }
        for (int i = 0; i < retained.size(); i++) {
            retained.get(i).setSort(i + 1);
        }
        assignmentSectionDb.updateBatch(retained);
    }

    /**
     * 注册事务回滚后的文件补偿删除。
     */
    private void registerRollbackCleanup(List<String> createdFileIds) {
        if (createdFileIds.isEmpty() || !TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        List<String> snapshot = new ArrayList<>(createdFileIds);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    deleteQuietly(snapshot);
                }
            }
        });
    }

    /**
     * 删除本次已复制的文件，失败静默。
     */
    private void deleteQuietly(List<String> fileIds) {
        for (String fileId : fileIds) {
            if (fileId == null || fileId.isBlank()) {
                continue;
            }
            try {
                fileCoreService.delete(fileId);
            }
            catch (RuntimeException ignored) {
                // 文件清理失败不覆盖原始异常
            }
        }
    }

    /**
     * 板块快照索引：来源板块 id 到快照实体。
     */
    private Map<Long, AssignmentSectionEntity> indexBySourceSection(List<AssignmentSectionEntity> current) {
        Map<Long, AssignmentSectionEntity> index = new HashMap<>();
        for (AssignmentSectionEntity entity : current) {
            if (entity.getSourceSectionId() != null) {
                index.putIfAbsent(entity.getSourceSectionId(), entity);
            }
        }
        return index;
    }

    /**
     * 句子快照序列化为 JSON。
     */
    private String toSentenceJson(List<LessonSentenceDTO> sentences) {
        List<AssignmentSentenceDTO> snapshot = new ArrayList<>();
        for (LessonSentenceDTO sentence : safeList(sentences)) {
            if (sentence == null) {
                continue;
            }
            AssignmentSentenceDTO dto = new AssignmentSentenceDTO();
            dto.setSeq(sentence.getSeq());
            dto.setLineNo(sentence.getLineNo());
            dto.setRoleName(sentence.getRoleName());
            dto.setText(sentence.getText());
            dto.setStartMs(sentence.getStartMs());
            dto.setEndMs(sentence.getEndMs());
            snapshot.add(dto);
        }
        return JSON.toJSONString(snapshot);
    }

    /**
     * 解析句子快照；损坏时返回空列表。
     */
    private List<AssignmentSentenceDTO> parseSentences(String snapshot) {
        if (snapshot == null || snapshot.isBlank()) {
            return List.of();
        }
        try {
            List<AssignmentSentenceDTO> sentences = JSON.parseArray(snapshot, AssignmentSentenceDTO.class);
            return sentences == null ? List.of() : sentences;
        }
        catch (RuntimeException ignored) {
            return List.of();
        }
    }

    /**
     * 句子是否全部带起止时间。
     */
    private boolean hasSentenceTiming(List<AssignmentSentenceDTO> sentences) {
        if (sentences.isEmpty()) {
            return false;
        }
        for (AssignmentSentenceDTO sentence : sentences) {
            if (sentence.getStartMs() == null || sentence.getEndMs() == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * 快照复制或写入失败统一转为教材内容不可用。
     */
    private RuntimeException contentUnavailable() {
        return AssignmentErrorCode.CONTENT_UNAVAILABLE.toException();
    }

    private AssignmentLessonDTO newLesson(AssignmentSectionDTO section) {
        AssignmentLessonDTO lesson = new AssignmentLessonDTO();
        lesson.setLessonId(section.getSourceLessonId());
        lesson.setTextbookName(section.getTextbookName());
        lesson.setUnitName(section.getUnitName());
        lesson.setLessonTitle(section.getLessonTitle());
        return lesson;
    }

    private AssignmentPageDTO newPage(AssignmentSectionDTO section) {
        AssignmentPageDTO page = new AssignmentPageDTO();
        page.setPageNo(section.getPageNo());
        page.setPageImageUrl(section.getPageImageUrl());
        page.setPageImageWidth(section.getPageImageWidth());
        page.setPageImageHeight(section.getPageImageHeight());
        return page;
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    private static int intValue(Integer value) {
        return value == null ? 0 : value;
    }

    private static double doubleValue(Double value) {
        return value == null ? 0D : value;
    }

    /**
     * 解析后的板块选择：课文、页、板块与读背开关。
     */
    private record ResolvedSection(LessonContentDTO lesson, LessonPageDTO page, LessonSectionDTO section,
                                   AssignmentSectionSelection selection) {
    }

    /**
     * 页图副本元数据。
     */
    private record PageImageSnapshot(String fileId, String contentType, Long size, Integer width, Integer height) {
    }

    /**
     * 音频副本元数据。
     */
    private record AudioSnapshot(String fileId, String fileName, String contentType, Long size, Integer durationMs) {
    }

    /**
     * 一次发布/修改内的文件复制上下文：去重与回滚清单。
     */
    private static final class CopyContext {

        private final List<String> createdFileIds = new ArrayList<>();

        private final Map<Long, PageImageSnapshot> pageImages = new HashMap<>();

        private final Map<String, AudioSnapshot> audios = new HashMap<>();
    }
}
