package cn.fish.cloud.classbuddy.core.lesson.content;

import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonContentDTO;
import cn.fish.cloud.classbuddy.core.lesson.content.entity.LessonSummaryDTO;

import java.util.List;

/**
 * 教材内容读取端口：作业发布时从这里读取课文页、板块、句子与音频元数据并冻结快照。
 *
 * <p>REQ-003 教材页/板块能力落地前的占位实现返回不可用；本地联调可使用 fixture 实现。</p>
 */
public interface LessonContentReader {

    /**
     * 列出可选课文。
     *
     * @return 课文摘要列表；内容不可用时返回空列表
     */
    List<LessonSummaryDTO> listLessons();

    /**
     * 读取单篇课文完整内容。
     *
     * @param lessonId 课文 id
     * @return 课文内容；不存在时抛出业务异常
     */
    LessonContentDTO getLesson(Long lessonId);
}
