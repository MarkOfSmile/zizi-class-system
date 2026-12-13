package cn.fish.cloud.classbuddy.webapp.assignment.controller;

import cn.fish.cloud.classbuddy.core.assignment.TeacherAssignmentQueryCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.MemberAssignmentStatusDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 教师查看班级成员作业状态接口：学生在本班的全部可见作业。
 */
@RestController
@RequestMapping("/api/v1/teacher/classes/{classId}/members/{memberId}/assignments")
@RequiredArgsConstructor
public class MemberAssignmentQueryController extends BaseController {

    private final TeacherAssignmentQueryCoreService teacherAssignmentQueryCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 班级成员在本班的可见作业状态。
     *
     * @param classId  班级 id
     * @param memberId 班级成员 id
     * @return 作业状态列表
     */
    @GetMapping
    public ResponseResult<List<MemberAssignmentStatusDTO>> list(@PathVariable Long classId,
                                                                @PathVariable Long memberId) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentQueryCoreService.memberAssignments(CurrentUser.id(), classId, memberId));
    }
}
