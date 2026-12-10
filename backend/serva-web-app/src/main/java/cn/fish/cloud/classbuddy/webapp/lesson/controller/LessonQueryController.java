package cn.fish.cloud.classbuddy.webapp.lesson.controller;

import cn.fish.cloud.classbuddy.core.lesson.LessonCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.lesson.converter.LessonConverter;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.LessonResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生侧课文详情接口。
 */
@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
public class LessonQueryController extends BaseController {

    private final LessonCoreService lessonCoreService;

    /**
     * 查询课文详情与句子列表；不返回示范音频元数据。
     *
     * @param id 课文 id
     * @return 课文详情
     */
    @GetMapping("/{id}")
    public ResponseResult<LessonResponse> detail(@PathVariable Long id) {
        return result(LessonConverter.toResponse(lessonCoreService.detailForStudent(id)));
    }
}
