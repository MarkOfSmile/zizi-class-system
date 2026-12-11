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
 * 作业书写任务表实体。
 */
@Getter
@Setter
@TableName("cs_homework_writing")
public class HomeworkWritingEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 学生用户 id */
    private Long userId;

    /** 状态：0 未提交，1 待批改，2 已通过，3 未通过 */
    private Integer status;

    /** 提交时间 */
    private LocalDateTime submittedAt;

    /** 批改时间 */
    private LocalDateTime gradedAt;

    /** 批改老师用户 id */
    private Long gradedBy;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public HomeworkWritingEntity() {
        this.status = 0;
        this.deleted = 0;
    }
}
