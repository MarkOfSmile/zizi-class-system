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
 * 朗读课文表实体。
 */
@Getter
@Setter
@TableName("cs_lesson")
public class LessonEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属课本 id */
    private Long textbookId;

    /** 单元名称 */
    private String unitName;

    /** 单元排序（管理员首次录入顺序） */
    private Integer unitSort;

    /** 课文标题 */
    private String title;

    /** 英文正文 */
    private String content;

    /** 句子数量 */
    private Integer sentenceCount;

    /** 示范音频文件 id */
    private String audioFileId;

    /** 示范音频原始文件名 */
    private String audioFileName;

    /** 示范音频 Content-Type */
    private String audioContentType;

    /** 示范音频大小（字节） */
    private Long audioSize;

    /** 示范音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 示范音频上传时间 */
    private LocalDateTime audioUploadedAt;

    /** 示范音频可练标记：0 未就绪，1 已就绪 */
    private Integer audioReady;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public LessonEntity() {
        this.sentenceCount = 0;
        this.audioReady = 0;
        this.deleted = 0;
    }
}
