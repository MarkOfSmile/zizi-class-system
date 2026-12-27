package cn.fish.cloud.classbuddy.webapp.assignment.controller;

import cn.fish.cloud.classbuddy.core.assignment.TeacherAssignmentCoreService;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentEditDTO;
import cn.fish.cloud.classbuddy.core.assignment.entity.AssignmentLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.assignment.converter.AssignmentConverter;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.AssignmentSaveRequest;
import cn.fish.cloud.classbuddy.webapp.assignment.entity.AssignmentUpdateRequest;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 老师班级作业接口：发布、修改、编辑详情与教材内容浏览。
 *
 * <p>出参直接复用 core DTO，不新建 Response 类，避免教师编辑与教材浏览两套同构模型漂移。</p>
 */
@RestController
@RequestMapping("/api/v1/teacher/homeworks")
@RequiredArgsConstructor
public class TeacherAssignmentController extends BaseController {

    private final TeacherAssignmentCoreService teacherAssignmentCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 发布作业。
     *
     * @param request 发布请求
     * @return 发布后的作业编辑详情
     */
    @PostMapping
    public ResponseResult<AssignmentEditDTO> publish(@RequestBody(required = false) AssignmentSaveRequest request) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentCoreService.publish(CurrentUser.id(),
                AssignmentConverter.toPublishCommand(request)));
    }

    /**
     * 修改作业。
     *
     * @param id      作业 id
     * @param request 修改请求
     * @return 修改后的作业编辑详情
     */
    @PutMapping("/{id}")
    public ResponseResult<AssignmentEditDTO> update(@PathVariable Long id,
                                                    @RequestBody(required = false) AssignmentUpdateRequest request) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentCoreService.update(CurrentUser.id(), id,
                AssignmentConverter.toUpdateCommand(request)));
    }

    /**
     * 作业编辑详情。
     *
     * @param id 作业 id
     * @return 作业编辑详情
     */
    @GetMapping("/{id}")
    public ResponseResult<AssignmentEditDTO> detail(@PathVariable Long id) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentCoreService.detailForEdit(CurrentUser.id(), id));
    }

    /**
     * 可选课文列表；传 classIds 时只返回这些班级已导入课本下的课文。
     *
     * @param classIds 目标班级 id 列表，可为空
     * @return 课文摘要列表
     */
    @GetMapping("/lessons")
    public ResponseResult<List<LessonSummaryDTO>> lessons(
            @RequestParam(required = false) List<Long> classIds) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentCoreService.listLessons(CurrentUser.id(), classIds));
    }

    /**
     * 浏览单篇课文内容。
     *
     * @param lessonId 课文 id
     * @return 课文页与板块内容
     */
    @GetMapping("/lessons/{lessonId}")
    public ResponseResult<AssignmentLessonDTO> lessonContent(@PathVariable Long lessonId) {
        teacherGuard.requireTeacher();
        return result(teacherAssignmentCoreService.lessonContent(lessonId));
    }
}
