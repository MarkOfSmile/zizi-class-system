package cn.fish.cloud.classbuddy.webapp.lesson.controller;

import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.lesson.converter.LessonConverter;
import cn.fish.cloud.classbuddy.webapp.lesson.entity.AudioLinkResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生侧示范音频接口：返回音频版本与带时效的读取直链。
 */
@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
public class LessonAudioController extends BaseController {

    private final LessonAudioCoreService lessonAudioCoreService;

    /**
     * 查询示范音频的版本与读取直链；音频未就绪时返回 15012。
     *
     * @param id 课文 id
     * @return 音频版本、直链与元数据
     */
    @GetMapping("/{id}/audio")
    public ResponseResult<AudioLinkResponse> audio(@PathVariable Long id) {
        return result(LessonConverter.toAudioLinkResponse(lessonAudioCoreService.audioLink(id)));
    }
}
