package cn.fish.cloud.classbuddy.infrastructure.repository.reading.entity;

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
 * 朗读练习记录表实体。
 */
@Getter
@Setter
@TableName("cs_reading_record")
public class ReadingRecordEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 练习用户 id */
    private Long userId;

    /** 课文 id */
    private Long lessonId;

    /** 练习当时的课本名称 */
    private String textbookName;

    /** 练习当时的单元名称 */
    private String unitName;

    /** 练习当时的课文标题 */
    private String lessonTitle;

    /** 整篇总分 0~100 */
    private Integer totalScore;

    /** 已练句数 */
    private Integer practicedCount;

    /** 课文总句数 */
    private Integer totalCount;

    /** 是否完成：0 未完成，1 已完成 */
    private Integer completed;

    /** 句子快照（JSON 数组文本） */
    private String sentenceSnapshot;

    /** 练习时间 */
    private LocalDateTime practicedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public ReadingRecordEntity() {
        this.completed = 0;
        this.deleted = 0;
    }
}
