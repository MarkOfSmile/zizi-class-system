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
 * 班级成员表实体（含待加入占位）。
 */
@Getter
@Setter
@TableName("cs_class_member")
public class ClassMemberEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 班级 id */
    private Long classId;

    /** 学生用户 id；待加入占位为空 */
    private Long userId;

    /** 班内显示姓名 */
    private String displayName;

    /** 姓名排序键（拼音/字母，小写去空格） */
    private String nameSort;

    /** 是否已加入：0 待加入，1 已加入 */
    private Integer joined;

    /** 加入时间 */
    private LocalDateTime joinedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public ClassMemberEntity() {
        this.joined = 0;
        this.deleted = 0;
    }
}
