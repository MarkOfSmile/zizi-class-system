package cn.fish.cloud.classbuddy.core.assignment;

import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOtherDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentRecordingDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentStudentListDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.ClassAssignmentSummaryDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.MemberAssignmentStatusDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.OtherReportDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.TeacherAssignmentStudentDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * 教师班级作业查询与批改核心服务：本班进度、学生详情、改分、其它批改与报表。
 *
 * <p>所有方法要求当前老师是班级创建者或协作教师；作业必须仍以该班为目标班级；
 * 学生必须是该班当前已加入成员。</p>
 */
public interface TeacherAssignmentQueryCoreService {

    /**
     * 本班作业列表与完成统计，按发布时间倒序。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @return 作业摘要列表；无作业返回空列表
     */
    List<ClassAssignmentSummaryDTO> classAssignments(Long teacherId, Long classId);

    /**
     * 单次作业下的本班学生状态列表，按姓名排序。
     *
     * @param teacherId    老师用户 id
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @return 学生状态列表
     */
    AssignmentStudentListDTO assignmentStudents(Long teacherId, Long classId, Long assignmentId);

    /**
     * 单个学生在某次作业下的板块进度、全部录音与其它作业详情。
     *
     * @param teacherId    老师用户 id
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @return 学生作业详情
     */
    TeacherAssignmentStudentDTO assignmentStudentDetail(Long teacherId, Long classId, Long assignmentId,
                                                        Long userId);

    /**
     * 修改读/背录音总分；改后有效次数与达标按新分数实时重算。
     *
     * @param teacherId    老师用户 id
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param recordingId  录音记录 id
     * @param score        新总分，0~100
     * @return 修改后的录音结果
     */
    AssignmentRecordingDTO updateRecordingScore(Long teacherId, Long classId, Long assignmentId, Long recordingId,
                                                Integer score);

    /**
     * 批改其它作业：通过/不通过并记录人工分。
     *
     * @param teacherId    老师用户 id
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param userId       学生用户 id
     * @param passed       是否通过
     * @param score        人工分，0~100；可为空表示不打分
     * @return 批改后的其它作业详情
     */
    AssignmentOtherDTO gradeOther(Long teacherId, Long classId, Long assignmentId, Long userId, Boolean passed,
                                  Integer score);

    /**
     * 其它作业报表：按作业标签与提交时间过滤，统计提交、批改与人工分。
     *
     * @param teacherId    老师用户 id
     * @param classId      班级 id
     * @param assignmentId 作业 id
     * @param tags         标签过滤；为空表示全部作业标签
     * @param from         提交日期下界（含）；为空不限
     * @param to           提交日期上界（含）；为空不限
     * @return 其它作业报表
     */
    OtherReportDTO otherReport(Long teacherId, Long classId, Long assignmentId, List<String> tags, LocalDate from,
                               LocalDate to);

    /**
     * 班级成员在本班的可见作业状态列表，按发布时间倒序。
     *
     * @param teacherId 老师用户 id
     * @param classId   班级 id
     * @param memberId  班级成员 id
     * @return 成员作业状态列表
     */
    List<MemberAssignmentStatusDTO> memberAssignments(Long teacherId, Long classId, Long memberId);
}
