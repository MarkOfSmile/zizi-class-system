package cn.fish.cloud.classbuddy.webapp.homework.controller;

import cn.fish.cloud.classbuddy.core.homework.TeacherHomeworkCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import cn.fish.cloud.classbuddy.webapp.homework.converter.HomeworkConverter;
import cn.fish.cloud.classbuddy.webapp.homework.entity.PendingWritingCountResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.PendingWritingResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.TeacherWritingDetailResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 老师待批改入口：跨班级汇总待批改书写、直接查看照片并批改。
 */
@RestController
@RequestMapping("/api/v1/teacher/grading")
@RequiredArgsConstructor
public class TeacherGradingController extends BaseController {

    private final TeacherHomeworkCoreService teacherHomeworkCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 当前老师全部待批改书写分页。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 待批改分页
     */
    @GetMapping("/pending")
    public ResponseResult<List<PendingWritingResponse>> pending(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "20") long pageSize) {
        teacherGuard.requireTeacher();
        return resultPage(teacherHomeworkCoreService.listPendingWritings(CurrentUser.id(), pageNum, pageSize)
                .map(HomeworkConverter::toPendingWritingResponse));
    }

    /**
     * 当前老师待批改书写总数。
     *
     * @return 数量
     */
    @GetMapping("/pending/count")
    public ResponseResult<PendingWritingCountResponse> pendingCount() {
        teacherGuard.requireTeacher();
        PendingWritingCountResponse response = new PendingWritingCountResponse();
        response.setCount(teacherHomeworkCoreService.countPendingWritings(CurrentUser.id()));
        return result(response);
    }

    /**
     * 查看指定学生书写详情与照片。
     *
     * @param homeworkId 作业 id
     * @param memberId   学生成员 id
     * @return 书写详情
     */
    @GetMapping("/{homeworkId}/members/{memberId}")
    public ResponseResult<TeacherWritingDetailResponse> writing(
            @PathVariable Long homeworkId,
            @PathVariable Long memberId) {
        teacherGuard.requireTeacher();
        return result(HomeworkConverter.toTeacherWritingDetailResponse(
                teacherHomeworkCoreService.writingForTeacher(CurrentUser.id(), homeworkId, memberId)));
    }
}
