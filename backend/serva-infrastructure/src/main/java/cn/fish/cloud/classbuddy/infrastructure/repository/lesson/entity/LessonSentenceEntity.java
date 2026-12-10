package cn.fish.cloud.classbuddy.infrastructure.repository.lesson.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 朗读课文句子表实体。
 */
@Getter
@Setter
@TableName("cs_lesson_sentence")
public class LessonSentenceEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属课文 id */
    private Long lessonId;

    /** 句序（从 1 开始） */
    private Integer seq;

    /** 句子文本 */
    private String text;

    /** 示范音频起始时间（毫秒），未定位为空 */
    private Integer startMs;

    /** 示范音频结束时间（毫秒），未定位为空 */
    private Integer endMs;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public LessonSentenceEntity() {
        this.deleted = 0;
    }
}
