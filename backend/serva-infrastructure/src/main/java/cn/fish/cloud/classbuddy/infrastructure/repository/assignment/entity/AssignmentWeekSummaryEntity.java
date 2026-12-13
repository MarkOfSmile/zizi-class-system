package cn.fish.cloud.classbuddy.infrastructure.repository.assignment.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 作业周汇总表实体。
 */
@Getter
@Setter
@TableName("cs_assignment_week_summary")
public class AssignmentWeekSummaryEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 班级 id */
    private Long classId;

    /** 周一日期 */
    private LocalDate weekStart;

    /** 周日日期 */
    private LocalDate weekEnd;

    /** 状态：0 更新中，1 已定稿 */
    private Integer status;

    /** 本周课文名称（JSON 数组文本） */
    private String lessonNames;

    /** 首次生成时间 */
    private LocalDateTime generatedAt;

    /** 定稿时间 */
    private LocalDateTime finalizedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public AssignmentWeekSummaryEntity() {
        this.status = 0;
        this.deleted = 0;
    }
}
