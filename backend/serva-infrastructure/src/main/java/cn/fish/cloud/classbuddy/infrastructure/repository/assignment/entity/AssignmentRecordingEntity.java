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
 * 作业读/背整段录音结果表实体。
 */
@Getter
@Setter
@TableName("cs_assignment_recording")
public class AssignmentRecordingEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long assignmentId;

    /** 学生用户 id */
    private Long userId;

    /** 作业板块快照 id */
    private Long sectionId;

    /** 模式：1 读，2 背 */
    private Integer mode;

    /** 系统评测总分（0~100） */
    private Integer systemScore;

    /** 老师修改后的总分（0~100）；为空时以系统总分为准 */
    private Integer teacherScore;

    /** 发音准确度分项得分 */
    private Integer accuracy;

    /** 流利度分项得分 */
    private Integer fluency;

    /** 完整度分项得分 */
    private Integer completion;

    /** 完整评测报告（JSON 文本） */
    private String reportJson;

    /** 提交时间 */
    private LocalDateTime submittedAt;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public AssignmentRecordingEntity() {
        this.deleted = 0;
    }
}
