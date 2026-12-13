package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity;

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
 * 作业目标班级表实体。
 */
@Getter
@Setter
@TableName("cs_assignment_class")
public class AssignmentClassEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long assignmentId;

    /** 目标班级 id */
    private Long classId;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public AssignmentClassEntity() {
        this.deleted = 0;
    }
}
