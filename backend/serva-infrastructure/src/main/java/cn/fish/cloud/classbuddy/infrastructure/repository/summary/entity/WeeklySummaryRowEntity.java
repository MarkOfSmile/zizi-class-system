package cn.fish.cloud.classbuddy.infrastructure.repository.summary.entity;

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
 * 周汇总学生行表实体。
 */
@Getter
@Setter
@TableName("cs_weekly_summary_row")
public class WeeklySummaryRowEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 汇总 id */
    private Long summaryId;

    /** 成员 id */
    private Long memberId;

    /** 显示姓名 */
    private String displayName;

    /** 姓名排序键 */
    private String nameSort;

    /** 听状态：1 ✓，0 ×，2 — */
    private Integer listenStatus;

    /** 读状态 */
    private Integer readStatus;

    /** 背状态 */
    private Integer reciteStatus;

    /** 纠正内容（JSON） */
    private String corrections;

    /** 详情快照（JSON） */
    private String detailSnapshot;

    /** 排序 */
    private Integer sortOrder;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public WeeklySummaryRowEntity() {
        this.listenStatus = 2;
        this.readStatus = 2;
        this.reciteStatus = 2;
        this.deleted = 0;
    }
}
