package cn.fish.cloud.classbuddy.core.summary.impl;

import cn.fish.cloud.classbuddy.common.page.PageData;
import cn.fish.cloud.classbuddy.core.errorcode.SummaryErrorCode;
import cn.fish.cloud.classbuddy.core.summary.WeeklySummaryQueryCoreService;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryAssignmentSnapshotDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryCorrectionDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryRowDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.SummaryStudentDetailDTO;
import cn.fish.cloud.classbuddy.core.summary.entity.WeeklySummaryDTO;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentWeekRowDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.AssignmentWeekSummaryDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekRowEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity.AssignmentWeekSummaryEntity;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.ClassTeacherDb;
import cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity.ClassEntity;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总查询核心服务实现：读取作业周汇总与读/背定稿快照。
 */
@Service
@RequiredArgsConstructor
public class WeeklySummaryQueryCoreServiceImpl implements WeeklySummaryQueryCoreService {

    private static final long MAX_PAGE_SIZE = 100;

    /** 状态：— */
    private static final int STATUS_NONE = 2;

    private static final String SNAPSHOT_ASSIGNMENTS = "assignments";

    private final AssignmentWeekSummaryDb assignmentWeekSummaryDb;

    private final AssignmentWeekRowDb assignmentWeekRowDb;

    private final ClassDb classDb;

    private final ClassTeacherDb classTeacherDb;

    @Override
    public PageData<WeeklySummaryDTO> listForTeacher(Long teacherId, Long classId, long pageNum, long pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw SummaryErrorCode.PAGE_INVALID.toException();
        }
        ClassEntity clazz = requireTeacherClass(teacherId, classId);
        PageData<AssignmentWeekSummaryEntity> page =
                assignmentWeekSummaryDb.queryPageByClass(classId, pageNum, pageSize);
        return page.map(entity -> toDto(entity, clazz.getName(), List.of()));
    }

    @Override
    public WeeklySummaryDTO detailForTeacher(Long teacherId, Long summaryId) {
        AssignmentWeekSummaryEntity summary = requireTeacherSummary(teacherId, summaryId);
        ClassEntity clazz = classDb.queryById(summary.getClassId());
        List<SummaryRowDTO> rows = new ArrayList<>();
        for (AssignmentWeekRowEntity row : assignmentWeekRowDb.queryBySummary(summaryId)) {
            rows.add(toRow(row));
        }
        return toDto(summary, clazz == null ? "" : clazz.getName(), rows);
    }

    @Override
    public SummaryStudentDetailDTO studentDetailForTeacher(Long teacherId, Long summaryId, Long memberId) {
        AssignmentWeekSummaryEntity summary = requireTeacherSummary(teacherId, summaryId);
        AssignmentWeekRowEntity row = memberId == null ? null
                : assignmentWeekRowDb.queryBySummaryAndMember(summaryId, memberId);
        if (row == null) {
            throw SummaryErrorCode.DETAIL_UNAVAILABLE.toException();
        }
        SummaryStudentDetailDTO detail = new SummaryStudentDetailDTO();
        detail.setMemberId(row.getMemberId());
        detail.setDisplayName(row.getDisplayName());
        detail.setWeekStart(summary.getWeekStart());
        detail.setWeekEnd(summary.getWeekEnd());
        detail.setListenStatus(STATUS_NONE);
        detail.setReadStatus(row.getReadStatus());
        detail.setReciteStatus(row.getReciteStatus());
        detail.setAssignments(parseAssignments(row.getDetailSnapshot()));
        return detail;
    }

    private AssignmentWeekSummaryEntity requireTeacherSummary(Long teacherId, Long summaryId) {
        AssignmentWeekSummaryEntity summary = summaryId == null ? null
                : assignmentWeekSummaryDb.queryById(summaryId);
        if (summary == null || !isClassTeacher(summary.getClassId(), teacherId)) {
            throw SummaryErrorCode.SUMMARY_NOT_FOUND.toException();
        }
        return summary;
    }

    private ClassEntity requireTeacherClass(Long teacherId, Long classId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        if (clazz == null || !isClassTeacher(clazz, teacherId)) {
            throw SummaryErrorCode.SUMMARY_NOT_FOUND.toException();
        }
        return clazz;
    }

    /**
     * 老师是班级创建者或协作教师。
     */
    private boolean isClassTeacher(Long classId, Long teacherId) {
        ClassEntity clazz = classId == null ? null : classDb.queryById(classId);
        return isClassTeacher(clazz, teacherId);
    }

    private boolean isClassTeacher(ClassEntity clazz, Long teacherId) {
        if (clazz == null || teacherId == null) {
            return false;
        }
        return teacherId.equals(clazz.getTeacherId())
                || classTeacherDb.queryByClassAndUser(clazz.getId(), teacherId) != null;
    }

    private WeeklySummaryDTO toDto(AssignmentWeekSummaryEntity entity, String className, List<SummaryRowDTO> rows) {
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

    private SummaryRowDTO toRow(AssignmentWeekRowEntity entity) {
        SummaryRowDTO row = new SummaryRowDTO();
        row.setMemberId(entity.getMemberId());
        row.setDisplayName(entity.getDisplayName());
        row.setListenStatus(STATUS_NONE);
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

    private List<SummaryAssignmentSnapshotDTO> parseAssignments(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            JSONObject snapshot = JSON.parseObject(json);
            JSONArray array = snapshot == null ? null : snapshot.getJSONArray(SNAPSHOT_ASSIGNMENTS);
            List<SummaryAssignmentSnapshotDTO> assignments = array == null ? null
                    : array.toJavaList(SummaryAssignmentSnapshotDTO.class);
            return assignments == null ? new ArrayList<>() : new ArrayList<>(assignments);
        }
        catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }
}
