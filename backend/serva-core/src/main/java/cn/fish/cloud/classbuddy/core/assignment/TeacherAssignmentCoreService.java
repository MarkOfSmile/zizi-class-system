package cn.fish.cloud.classbuddy.core.assignment;

import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentEditDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentLessonDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.PublishAssignmentCommand;
import cn.fish.cloud.classbuddy.core.assignment.entity.UpdateAssignmentCommand;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;

import java.util.List;

/**
 * 老师班级作业核心服务：发布、修改、编辑详情与教材内容浏览。
 */
public interface TeacherAssignmentCoreService {

    /**
     * 发布作业：校验目标班级与板块选择，冻结页图/音频/文字快照并写入标签。
     *
     * @param teacherId 老师用户 id
     * @param command   发布命令
     * @return 发布后的作业编辑详情
     */
    AssignmentEditDTO publish(Long teacherId, PublishAssignmentCommand command);

    /**
     * 修改作业：班级与作业名称不变，板块、指标、其它说明/标签与截止时间可改。
     *
     * @param teacherId    老师用户 id
     * @param assignmentId 作业 id
     * @param command      修改命令
     * @return 修改后的作业编辑详情
     */
    AssignmentEditDTO update(Long teacherId, Long assignmentId, UpdateAssignmentCommand command);

    /**
     * 老师作业编辑详情：仅作业创建者可查看。
     *
     * @param teacherId    老师用户 id
     * @param assignmentId 作业 id
     * @return 作业编辑详情
     */
    AssignmentEditDTO detailForEdit(Long teacherId, Long assignmentId);

    /**
     * 可选课文列表，供老师按课本/单元/页面/板块选择作业内容。
     *
     * @param teacherId 老师用户 id
     * @param classIds  目标班级 id 列表；非空时只返回这些班级已导入课本下的课文
     * @return 课文摘要列表；内容未接入或班级未导入课本时为空列表
     */
    List<LessonSummaryDTO> listLessons(Long teacherId, List<Long> classIds);

    /**
     * 浏览单篇课文内容（页图与板块音频签名直链），读背开关均为关闭。
     *
     * @param lessonId 课文 id
     * @return 课文内容
     */
    AssignmentLessonDTO lessonContent(Long lessonId);
}
