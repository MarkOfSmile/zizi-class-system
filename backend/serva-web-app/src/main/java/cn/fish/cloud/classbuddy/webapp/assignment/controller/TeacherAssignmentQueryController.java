package cn.fish.cloud.classbuddy.webapp.assignment.controller;

import cn.fish.cloud.classbuddy.core.assignment.TeacherAssignmentQueryCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentStudentListDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.ClassAssignmentSummaryDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.OtherReportDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.TeacherAssignmentStudentDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.OtherGradeRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.RecordingScoreRequest;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 教师按班级查看作业与批改接口：本班作业列表、学生状态、学生详情、改分、其它批改与报表。
 */
@RestController
@RequestMapping("/api/v1/teacher/classes/{classId}/assignments")
@RequiredArgsConstructor
public class TeacherAssignmentQueryController extends BaseController {

    private final TeacherAssignmentQueryCoreService teacherAssignmentQueryCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 本班作业列表与完成统计。
     *
     * @param classId 班级 id
     * @return 作业摘要列表
     */
    @GetMapping
    public ResponseResult<List<ClassAssignmentSummaryDTO>> list(@PathVariable Long classId) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.classAssignments(CurrentUser.id(), classId));
    }

    /**
     * 单次作业下的本班学生状态。
     *
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @return 学生状态列表
     */
    @GetMapping("/{assignmentId}/students")
    public ResponseResult<AssignmentStudentListDTO> students(@PathVariable Long classId,
                                                             @PathVariable Long assignmentId) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.assignmentStudents(CurrentUser.id(), classId,
                assignmentId));
    }

    /**
     * 单个学生在某次作业下的详情。
     *
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @return 学生作业详情
     */
    @GetMapping("/{assignmentId}/students/{userId}")
    public ResponseResult<TeacherAssignmentStudentDTO> studentDetail(@PathVariable Long classId,
                                                                     @PathVariable Long assignmentId,
                                                                     @PathVariable Long userId) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.assignmentStudentDetail(CurrentUser.id(), classId,
                assignmentId, userId));
    }

    /**
     * 修改读/背录音总分。
     *
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param recordingId  录音记录 id
     * @param request      新总分
     * @return 修改后的录音结果
     */
    @PutMapping("/{assignmentId}/recordings/{recordingId}/score")
    public ResponseResult<AssignmentRecordingDTO> updateScore(@PathVariable Long classId,
                                                              @PathVariable Long assignmentId,
                                                              @PathVariable Long recordingId,
                                                              @RequestBody(required = false)
                                                              RecordingScoreRequest request) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.updateRecordingScore(CurrentUser.id(), classId,
                assignmentId, recordingId, request == null ? null : request.getScore()));
    }

    /**
     * 批改其它作业。
     *
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @param request      通过/不通过与人工分
     * @return 批改后的其它作业详情
     */
    @PutMapping("/{assignmentId}/students/{userId}/other/grade")
    public ResponseResult<AssignmentOtherDTO> gradeOther(@PathVariable Long classId,
                                                         @PathVariable Long assignmentId,
                                                         @PathVariable Long userId,
                                                         @RequestBody(required = false)
                                                         OtherGradeRequest request) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.gradeOther(CurrentUser.id(), classId, assignmentId,
                userId, request == null ? null : request.getPassed(),
                request == null ? null : request.getScore()));
    }

    /**
     * 其它作业报表。
     *
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param tags         标签过滤
     * @param from         提交日期下界（含）
     * @param to           提交日期上界（含）
     * @return 其它作业报表
     */
    @GetMapping("/{assignmentId}/other-report")
    public ResponseResult<OtherReportDTO> otherReport(
            @PathVariable Long classId,
            @PathVariable Long assignmentId,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.otherReport(CurrentUser.id(), classId, assignmentId,
                tags, from, to));
    }
}
