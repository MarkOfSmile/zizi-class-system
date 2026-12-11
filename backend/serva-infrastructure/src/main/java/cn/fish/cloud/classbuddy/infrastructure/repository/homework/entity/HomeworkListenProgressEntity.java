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
 * 作业听力进度表实体。
 */
@Getter
@Setter
@TableName("cs_homework_listen_progress")
public class HomeworkListenProgressEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long homeworkId;

    /** 学生用户 id */
    private Long userId;

    /** 作业课文快照 id */
    private Long homeworkLessonId;

    /** 已听位置（毫秒，只增不减） */
    private Integer listenedMs;

    /** 是否听完：0 未完成，1 已完成 */
    private Integer completed;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public HomeworkListenProgressEntity() {
        this.listenedMs = 0;
        this.completed = 0;
        this.deleted = 0;
    }
}
