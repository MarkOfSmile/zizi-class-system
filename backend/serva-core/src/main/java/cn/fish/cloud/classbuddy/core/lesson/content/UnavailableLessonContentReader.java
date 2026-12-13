package cn.fish.cloud.classbuddy.core.lesson.content;

import cn.fish.cloud.classbuddy.core.errorcode.AssignmentErrorCode;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 教材内容未接入时的占位实现：列表为空，读取单篇直接提示内容暂不可用。
 */
@Service
@ConditionalOnProperty(name = "serva.lesson-content.provider", havingValue = "unconfigured", matchIfMissing = true)
public class UnavailableLessonContentReader implements LessonContentReader {

    @Override
    public List<LessonSummaryDTO> listLessons() {
        return List.of();
    }

    @Override
    public LessonContentDTO getLesson(Long lessonId) {
        throw AssignmentErrorCode.CONTENT_UNAVAILABLE.toException();
    }
}
