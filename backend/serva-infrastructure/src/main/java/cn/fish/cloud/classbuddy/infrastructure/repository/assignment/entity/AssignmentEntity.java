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
 * 班级作业头表实体。
 */
@Getter
@Setter
@TableName("cs_assignment")
public class AssignmentEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 发布老师用户 id */
    private Long teacherId;

    /** 作业名称 */
    private String title;

    /** 读分数线（0~100） */
    private Integer readScoreLine;

    /** 读有效次数（1~10） */
    private Integer readValidCount;

    /** 背分数线（0~100） */
    private Integer reciteScoreLine;

    /** 其它作业说明（0~500 字） */
    private String otherDescription;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间（学生可见性与周汇总归属依据） */
    private LocalDateTime publishedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public AssignmentEntity() {
        this.deleted = 0;
    }
}
