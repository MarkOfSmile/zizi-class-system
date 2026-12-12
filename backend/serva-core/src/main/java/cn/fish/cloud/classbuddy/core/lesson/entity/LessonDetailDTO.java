package cn.fish.cloud.classbuddy.core.lesson.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 课文详情业务对象：学生侧与管理端共用的字段。
 */
@Getter
@Setter
public class LessonDetailDTO {

    /** 课文 id */
    private Long id;

    /** 所属课本 id */
    private Long textbookId;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String title;

    /** 句子数量 */
    private Integer sentenceCount;

    /** 示范音频是否就绪 */
    private boolean audioReady;

    /** 示范音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 示范音频版本：当前音频文件 id，替换音频即变化；未上传音频为空 */
    private String audioVersion;

    /** 句子列表，按句序升序 */
    private List<SentenceDTO> sentences = new ArrayList<>();
}
