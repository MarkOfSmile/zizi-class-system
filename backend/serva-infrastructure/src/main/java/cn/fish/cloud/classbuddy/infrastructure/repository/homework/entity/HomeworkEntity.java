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
 * 班级作业表实体。
 */
@Getter
@Setter
@TableName("cs_homework")
public class HomeworkEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 发布老师用户 id */
    private Long teacherId;

    /** 作业名称（按发布日期自动生成） */
    private String title;

    /** 书写要求 */
    private String writingRequirement;

    /** 截止时间 */
    private LocalDateTime dueAt;

    /** 发布时间（周汇总归属依据） */
    private LocalDateTime publishedAt;

    /** 课文列表版本 */
    private Integer lessonVersion;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public HomeworkEntity() {
        this.lessonVersion = 1;
        this.deleted = 0;
    }
}
