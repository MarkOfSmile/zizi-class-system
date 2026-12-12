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
 * 班级协作教师表实体（创建者以外的教师）。
 */
@Getter
@Setter
@TableName("cs_class_teacher")
public class ClassTeacherEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 班级 id */
    private Long classId;

    /** 教师用户 id */
    private Long userId;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public ClassTeacherEntity() {
        this.deleted = 0;
    }
}
