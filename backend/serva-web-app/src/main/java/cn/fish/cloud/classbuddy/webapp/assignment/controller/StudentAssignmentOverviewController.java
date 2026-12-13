package cn.fish.cloud.classbuddy.webapp.assignment.controller;

import cn.fish.cloud.classbuddy.core.assignment.StudentAssignmentCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentOverviewDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生首页作业聚合接口。
 *
 * <p>出参直接复用 core DTO，保持与 APP 契约一致。</p>
 */
@RestController
@RequestMapping("/api/v1/homeworks/overview")
@RequiredArgsConstructor
public class StudentAssignmentOverviewController extends BaseController {

    private final StudentAssignmentCoreService studentAssignmentCoreService;

    /**
     * 首页作业聚合：已加入班级、课本预览与跨班作业任务。
     *
     * @return 首页聚合
     */
    @GetMapping
    public ResponseResult<AssignmentOverviewDTO> overview() {
        return result(studentAssignmentCoreService.overview(CurrentUser.id()));
    }
}
