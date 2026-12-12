package cn.fish.cloud.classbuddy.infrastructure.repository.homework.entity;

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
 * 作业课文快照表实体。
 */
@Getter
@Setter
@TableName("cs_homework_lesson")
public class HomeworkLessonEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 原课文 id */
    private Long lessonId;

    /** 快照课本名称 */
    private String textbookName;

    /** 快照单元名称 */
    private String unitName;

    /** 快照课文标题 */
    private String lessonTitle;

    /** 作业内顺序（从 1 开始） */
    private Integer sort;

    /** 作业音频副本文件 id */
    private String audioFileId;

    /** 快照对应的原课文音频版本（发布时的 audio_file_id），用于与课本共用音频缓存 */
    private String audioVersion;

    /** 音频原始文件名 */
    private String audioFileName;

    /** 音频 Content-Type */
    private String audioContentType;

    /** 音频大小（字节） */
    private Long audioSize;

    /** 音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 音频是否可听：0 否，1 是 */
    private Integer audioReady;

    /** 句子快照（JSON 数组文本） */
    private String sentenceSnapshot;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public HomeworkLessonEntity() {
        this.audioReady = 0;
        this.deleted = 0;
    }
}
