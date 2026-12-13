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
 * 作业周汇总学生行表实体。
 */
@Getter
@Setter
@TableName("cs_assignment_week_row")
public class AssignmentWeekRowEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 周汇总 id */
    private Long summaryId;

    /** 班级成员 id */
    private Long memberId;

    /** 班内显示姓名 */
    private String displayName;

    /** 姓名排序键（中文拼音、英文小写、去空格） */
    private String nameSort;

    /** 读：1 ✓，0 ×，2 — */
    private Integer readStatus;

    /** 背：1 ✓，0 ×，2 — */
    private Integer reciteStatus;

    /** 纠正内容（JSON 数组文本） */
    private String corrections;

    /** 读/背详情快照（JSON 文本） */
    private String detailSnapshot;

    /** 学生行排序 */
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

    public AssignmentWeekRowEntity() {
        this.readStatus = 2;
        this.reciteStatus = 2;
        this.deleted = 0;
    }
}
