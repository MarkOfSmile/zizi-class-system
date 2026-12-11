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
 * 作业听/读/背任务状态表实体。
 */
@Getter
@Setter
@TableName("cs_homework_task_status")
public class HomeworkTaskStatusEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 学生用户 id */
    private Long userId;

    /** 任务类型：1 听，2 读，3 背 */
    private Integer taskType;

    /** 状态：0 未开始，1 进行中，2 已完成/已提交 */
    private Integer status;

    /** 读/背提交时的课文版本 */
    private Integer submittedVersion;

    /** 完成/提交时间 */
    private LocalDateTime submittedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public HomeworkTaskStatusEntity() {
        this.status = 0;
        this.deleted = 0;
    }
}
