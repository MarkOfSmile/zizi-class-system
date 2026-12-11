package cn.fish.cloud.classbuddy.webapp.homework.controller;

import cn.fish.cloud.classbuddy.core.homework.TeacherHomeworkCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import cn.fish.cloud.classbuddy.webapp.homework.converter.HomeworkConverter;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkEditResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 老师班级作业列表接口：进入已发布作业修改。
 */
@RestController
@RequestMapping("/api/v1/teacher/classes")
@RequiredArgsConstructor
public class TeacherClassHomeworkController extends BaseController {

    private final TeacherHomeworkCoreService teacherHomeworkCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 班级已发布作业分页。
     *
     * @param classId  班级 id
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 作业分页
     */
    @GetMapping("/{classId}/homeworks")
    public ResponseResult<List<HomeworkEditResponse>> list(@PathVariable Long classId,
                                                           @RequestParam(defaultValue = "1") long pageNum,
                                                           @RequestParam(defaultValue = "20") long pageSize) {
        teacherGuard.requireTeacher();
        return resultPage(teacherHomeworkCoreService.listForClass(CurrentUser.id(), classId, pageNum, pageSize)
                .map(HomeworkConverter::toEditResponse));
    }
}
