package cn.fish.cloud.classbuddy.webapp.homework.controller;

import cn.fish.cloud.classbuddy.core.homework.TeacherHomeworkCoreService;
import cn.fish.cloud.classbuddy.core.homework.entity.HomeworkFileStreamDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.common.CurrentUser;
import cn.fish.cloud.classbuddy.webapp.common.StreamResponseSupport;
import cn.fish.cloud.classbuddy.webapp.common.TeacherGuard;
import cn.fish.cloud.classbuddy.webapp.homework.converter.HomeworkConverter;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkEditResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkSaveRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkUpdateRequest;
import cn.fish.cloud.classbuddy.webapp.homework.entity.HomeworkWritingResponse;
import cn.fish.cloud.classbuddy.webapp.homework.entity.WritingGradeRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;

/**
 * 老师作业接口：发布、修改、编辑详情与书写批改。
 */
@RestController
@RequestMapping("/api/v1/teacher/homeworks")
@RequiredArgsConstructor
public class TeacherHomeworkController extends BaseController {

    private final TeacherHomeworkCoreService teacherHomeworkCoreService;

    private final TeacherGuard teacherGuard;

    /**
     * 发布作业。
     *
     * @param request 发布请求
     * @return 发布后的作业编辑详情
     */
    @PostMapping
    public ResponseResult<HomeworkEditResponse> publish(@RequestBody(required = false) HomeworkSaveRequest request) {
        teacherGuard.requireTeacher();
        return result(HomeworkConverter.toEditResponse(teacherHomeworkCoreService.publish(CurrentUser.id(),
                HomeworkConverter.toPublishCommand(request))));
    }

    /**
     * 修改作业。
     *
     * @param id      作业 id
     * @param request 修改请求
     * @return 修改后的作业编辑详情
     */
    @PutMapping("/{id}")
    public ResponseResult<HomeworkEditResponse> update(@PathVariable Long id,
                                                       @RequestBody(required = false)
                                                       HomeworkUpdateRequest request) {
        teacherGuard.requireTeacher();
        return result(HomeworkConverter.toEditResponse(teacherHomeworkCoreService.update(CurrentUser.id(), id,
                HomeworkConverter.toUpdateCommand(request))));
    }

    /**
     * 老师作业编辑详情。
     *
     * @param id 作业 id
     * @return 作业编辑详情
     */
    @GetMapping("/{id}")
    public ResponseResult<HomeworkEditResponse> detail(@PathVariable Long id) {
        teacherGuard.requireTeacher();
        return result(HomeworkConverter.toEditResponse(
                teacherHomeworkCoreService.detailForTeacher(CurrentUser.id(), id)));
    }

    /**
     * 批改学生书写。
     *
     * @param homeworkId 作业 id
     * @param memberId   学生成员 id
     * @param request    批改请求
     * @return 书写任务
     */
    @PutMapping("/{homeworkId}/members/{memberId}/writing/grade")
    public ResponseResult<HomeworkWritingResponse> grade(
            @PathVariable Long homeworkId,
            @PathVariable Long memberId,
            @RequestBody(required = false) WritingGradeRequest request) {
        teacherGuard.requireTeacher();
        return result(HomeworkConverter.toWritingResponse(teacherHomeworkCoreService.gradeWriting(
                CurrentUser.id(), homeworkId, memberId, request == null ? null : request.getPassed())));
    }

    /**
     * 老师查看学生书写照片。
     *
     * @param homeworkId 作业 id
     * @param memberId   学生成员 id
     * @param photoId    照片 id
     * @param response   原始响应
     * @throws IOException 写流失败
     */
    @GetMapping("/{homeworkId}/members/{memberId}/writing/photos/{photoId}")
    public void photo(@PathVariable Long homeworkId,
                      @PathVariable Long memberId,
                      @PathVariable Long photoId,
                      HttpServletResponse response) throws IOException {
        teacherGuard.requireTeacher();
        HomeworkFileStreamDTO stream = teacherHomeworkCoreService.openWritingPhoto(CurrentUser.id(), homeworkId,
                memberId, photoId);
        try (InputStream input = stream.inputStream()) {
            StreamResponseSupport.writeFile(input, stream.length(), stream.contentType(), response);
        }
    }
}
