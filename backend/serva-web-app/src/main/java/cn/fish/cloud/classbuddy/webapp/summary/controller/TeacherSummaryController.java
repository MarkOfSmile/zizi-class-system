package cn.fish.cloud.classbuddy.webapp.summary.controller;

import cn.fish.cloud.classbuddy.core.summary.WeeklySummaryQueryCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import cn.fish.cloud.classbuddy.webapp.summary.converter.WeeklySummaryConverter;
import cn.fish.cloud.classbuddy.webapp.summary.entity.SummaryStudentDetailResponse;
import cn.fish.cloud.classbuddy.webapp.summary.entity.WeeklySummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 老师周汇总接口：历史分页、汇总详情与学生详情。
 */
@RestController
@RequestMapping("/api/v1/teacher")
@RequiredArgsConstructor
public class TeacherSummaryController extends BaseController {

    private final WeeklySummaryQueryCoreService weeklySummaryQueryCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 班级历史周汇总分页。
     *
     * @param classId  班级 id
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 汇总分页
     */
    @GetMapping("/classes/{classId}/weekly-summaries")
    public ResponseResult<List<WeeklySummaryResponse>> list(@PathVariable Long classId,
                                                            @RequestParam(defaultValue = "1") long pageNum,
                                                            @RequestParam(defaultValue = "20") long pageSize) {
        teacherGuard.requireTeacher();
        return resultPage(weeklySummaryQueryCoreService.listForTeacher(CurrentUser.id(), classId, pageNum, pageSize)
                .map(WeeklySummaryConverter::toResponse));
    }

    /**
     * 周汇总详情。
     *
     * @param id 汇总 id
     * @return 汇总详情
     */
    @GetMapping("/weekly-summaries/{id}")
    public ResponseResult<WeeklySummaryResponse> detail(@PathVariable Long id) {
        teacherGuard.requireTeacher();
        return result(WeeklySummaryConverter.toResponse(
                weeklySummaryQueryCoreService.detailForTeacher(CurrentUser.id(), id)));
    }

    /**
     * 周汇总学生详情。
     *
     * @param id       汇总 id
     * @param memberId 成员 id
     * @return 学生详情
     */
    @GetMapping("/weekly-summaries/{id}/members/{memberId}")
    public ResponseResult<SummaryStudentDetailResponse> studentDetail(@PathVariable Long id,
                                                                     @PathVariable Long memberId) {
        teacherGuard.requireTeacher();
        return result(WeeklySummaryConverter.toStudentDetailResponse(
                weeklySummaryQueryCoreService.studentDetailForTeacher(CurrentUser.id(), id, memberId)));
    }
}
