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
 * 作业逐句评测结果表实体。
 */
@Getter
@Setter
@TableName("cs_homework_sentence_result")
public class HomeworkSentenceResultEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 学生用户 id */
    private Long userId;

    /** 任务类型：2 读，3 背 */
    private Integer taskType;

    /** 作业课文快照 id */
    private Long homeworkLessonId;

    /** 句序 */
    private Integer seq;

    /** 参考句快照 */
    private String textSnapshot;

    /** 有效评测次数 */
    private Integer attempts;

    /** 最好一次逐词结果（JSON） */
    private String bestWords;

    /** 最好一次问题词（JSON） */
    private String bestProblemWords;

    /** 最好一次问题词数 */
    private Integer bestProblemCount;

    /** 最好一次读对词数 */
    private Integer bestCorrectCount;

    /** 最好一次评测时间 */
    private LocalDateTime bestAttemptAt;

    /** 最近一次逐词结果（JSON） */
    private String lastWords;

    /** 最近一次评测时间 */
    private LocalDateTime lastAttemptAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public HomeworkSentenceResultEntity() {
        this.attempts = 0;
        this.deleted = 0;
    }
}
