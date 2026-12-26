package cn.fish.cloud.classbuddy.infrastructure.repository.clazz.entity;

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
 * 班级入班申请表实体。
 */
@Getter
@Setter
@TableName("cs_class_join_request")
public class ClassJoinRequestEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 班级 id */
    private Long classId;

    /** 申请学生用户 id */
    private Long userId;

    /** 申请填写的班内显示姓名 */
    private String displayName;

    /** 状态：0 待处理，1 已同意，2 已拒绝 */
    private Integer status;

    /** 审批老师用户 id */
    private Long reviewedBy;

    /** 审批时间 */
    private LocalDateTime reviewedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public ClassJoinRequestEntity() {
        this.status = 0;
        this.deleted = 0;
    }
}
