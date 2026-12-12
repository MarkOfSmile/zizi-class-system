package cn.fish.cloud.classbuddy.core.summary.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.clazz.support.ClassTeacherAccessSupport;
import cn.fish.cloud.classbuddy.core.errorcode.SummaryErrorCode;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkWritingDTO;
import cn.fish.cloud.classbuddy.core.homework.support.HomeworkTaskSupport;
import cn.fish.cloud.classbuddy.core.summary.WeeklySummaryQueryCoreService;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryCorrectionDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryDetailSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryHomeworkSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryRowDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryStudentDetailDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.WeeklySummaryDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassMemberDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassMemberEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.HomeworkDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity.HomeworkEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.WeeklySummaryRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity.WeeklySummaryRowEntity;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总查询核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class WeeklySummaryQueryCoreServiceImpl implements WeeklySummaryQueryCoreService {

    private static final long MAX_PAGE_SIZE = 100;

    private final WeeklySummaryDb weeklySummaryDb;

    private final WeeklySummaryRowDb weeklySummaryRowDb;

    private final ClassDb classDb;

    private final ClassMemberDb classMemberDb;

    private final HomeworkDb homeworkDb;

    private final HomeworkTaskSupport homeworkTaskSupport;

    private final ClassTeacherAccessSupport classTeacherAccessSupport;

    @Override
    public PageData<WeeklySummaryDTO> listForTeacher(Long teacherId, Long classId, long pageNum, long pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw SummaryErrorCode.PAGE_INVALID.toException();
        }
        ClassEntity clazz = requireTeacherClass(teacherId, classId);
        PageData<WeeklySummaryEntity> page = weeklySummaryDb.queryPageByClass(classId, pageNum, pageSize);
        return page.map(entity -> toDto(entity, clazz.getName(), List.of()));
    }

    @Override
    public WeeklySummaryDTO detailForTeacher(Long teacherId, Long summaryId) {
        WeeklySummaryEntity summary = requireTeacherSummary(teacherId, summaryId);
        ClassEntity clazz = classDb.queryById(summary.getClassId());
        List<SummaryRowDTO> rows = new ArrayList<>();
        for (WeeklySummaryRowEntity row : weeklySummaryRowDb.queryBySummary(summaryId)) {
            rows.add(toRow(row));
        }
        return toDto(summary, clazz == null ? "" : clazz.getName(), rows);
    }

    @Override
    public SummaryStudentDetailDTO studentDetailForTeacher(Long teacherId, Long summaryId, Long memberId) {
        WeeklySummaryEntity summary = requireTeacherSummary(teacherId, summaryId);
        WeeklySummaryRowEntity row = memberId == null ? null
                : weeklySummaryRowDb.queryBySummaryAndMember(summaryId, memberId);
        ClassMemberEntity member = memberId == null ? null : classMemberDb.queryById(memberId);
        if (row == null || member == null || !summary.getClassId().equals(member.getClassId())) {
            throw SummaryErrorCode.DETAIL_UNAVAILABLE.toException();
        }
        SummaryStudentDetailDTO detail = new SummaryStudentDetailDTO();
        detail.setMemberId(row.getMemberId());
        detail.setDisplayName(row.getDisplayName());
        detail.setWeekStart(summary.getWeekStart());
        detail.setWeekEnd(summary.getWeekEnd());
        detail.setListenStatus(row.getListenStatus());
        detail.setReadStatus(row.getReadStatus());
        detail.setReciteStatus(row.getReciteStatus());
        SummaryDetailSnapshotDTO snapshot = parseSnapshot(row.getDetailSnapshot());
        for (SummaryHomeworkSnapshotDTO homeworkSnapshot : snapshot.getHomeworks()) {
            HomeworkEntity homework = homeworkSnapshot.getHomeworkId() == null ? null
                    : homeworkDb.queryById(homeworkSnapshot.getHomeworkId());
            if (homework == null) {
                continue;
            }
            HomeworkWritingDTO writing;
            if (member.getUserId() == null) {
                writing = new HomeworkWritingDTO();
                writing.setStatus(0);
            }
            else {
                writing = homeworkTaskSupport.writing(homework, member.getUserId());
            }
            homeworkSnapshot.setWriting(writing);
            detail.getHomeworks().add(homeworkSnapshot);
        }
        return detail;
    }

    private WeeklySummaryEntity requireTeacherSummary(Long teacherId, Long summaryId) {
        WeeklySummaryEntity summary = summaryId == null ? null : weeklySummaryDb.queryById(summaryId);
        if (summary == null) {
            throw SummaryErrorCode.SUMMARY_NOT_FOUND.toException();
        }
        ClassEntity clazz = classDb.queryById(summary.getClassId());
        if (!classTeacherAccessSupport.isClassTeacher(clazz, teacherId)) {
            throw SummaryErrorCode.SUMMARY_NOT_FOUND.toException();
        }
        return summary;
    }

    private ClassEntity requireTeacherClass(Long teacherId, Long classId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        if (!classTeacherAccessSupport.isClassTeacher(clazz, teacherId)) {
            throw SummaryErrorCode.SUMMARY_NOT_FOUND.toException();
        }
        return clazz;
    }

    private WeeklySummaryDTO toDto(WeeklySummaryEntity entity, String className, List<SummaryRowDTO> rows) {
        WeeklySummaryDTO dto = new WeeklySummaryDTO();
        dto.setId(entity.getId());
        dto.setClassId(entity.getClassId());
        dto.setClassName(className);
        dto.setWeekStart(entity.getWeekStart());
        dto.setWeekEnd(entity.getWeekEnd());
        dto.setStatus(entity.getStatus());
        dto.setLessonNames(parseLessonNames(entity.getLessonNames()));
        dto.setGeneratedAt(entity.getGeneratedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        dto.setFinalizedAt(entity.getFinalizedAt());
        dto.setRows(new ArrayList<>(rows));
        return dto;
    }

    private SummaryRowDTO toRow(WeeklySummaryRowEntity entity) {
        SummaryRowDTO row = new SummaryRowDTO();
        row.setMemberId(entity.getMemberId());
        row.setDisplayName(entity.getDisplayName());
        row.setListenStatus(entity.getListenStatus());
        row.setReadStatus(entity.getReadStatus());
        row.setReciteStatus(entity.getReciteStatus());
        row.setSortOrder(entity.getSortOrder());
        row.setCorrections(parseCorrections(entity.getCorrections()));
        return row;
    }

    private List<String> parseLessonNames(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<String> names = JSON.parseArray(json, String.class);
            return names == null ? new ArrayList<>() : new ArrayList<>(names);
        }
        catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }

    private List<SummaryCorrectionDTO> parseCorrections(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<SummaryCorrectionDTO> corrections = JSON.parseArray(json, SummaryCorrectionDTO.class);
            return corrections == null ? new ArrayList<>() : new ArrayList<>(corrections);
        }
        catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }

    private SummaryDetailSnapshotDTO parseSnapshot(String json) {
        if (json == null || json.isBlank()) {
            return new SummaryDetailSnapshotDTO();
        }
        try {
            SummaryDetailSnapshotDTO snapshot = JSON.parseObject(json, SummaryDetailSnapshotDTO.class);
            return snapshot == null ? new SummaryDetailSnapshotDTO() : snapshot;
        }
        catch (RuntimeException e) {
            return new SummaryDetailSnapshotDTO();
        }
    }
}
