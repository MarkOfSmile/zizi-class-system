package cn.fish.cloud.classbuddy.core.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 课文新建/修改命令。
 */
@Getter
@Setter
public class SaveLessonCommand {

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String title;

    /** 英文正文 */
    private String content;

    /** 最终句子列表（按句序） */
    private List<SentenceInput> sentences;
}
