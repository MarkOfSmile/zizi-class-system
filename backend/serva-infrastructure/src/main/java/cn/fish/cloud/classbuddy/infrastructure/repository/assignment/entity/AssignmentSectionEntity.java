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
 * 作业板块快照表实体。
 *
 * <p>发布/修改时冻结页图、框比例、文字、句子与音频元数据，教材后续修改不影响已发布作业。</p>
 */
@Getter
@Setter
@TableName("cs_assignment_section")
public class AssignmentSectionEntity {

    /** 主键 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作业 id */
    private Long assignmentId;

    /** 来源课文 id */
    private Long sourceLessonId;

    /** 来源课文页 id */
    private Long sourcePageId;

    /** 来源板块 id */
    private Long sourceSectionId;

    /** 作业内板块顺序（从 1 开始） */
    private Integer sort;

    /** 快照课本名称 */
    private String textbookName;

    /** 快照单元名称 */
    private String unitName;

    /** 快照课文标题 */
    private String lessonTitle;

    /** 快照书上页码 */
    private Integer pageNo;

    /** 板块编号（A/B/C/D） */
    private String sectionCode;

    /** 板块标题 */
    private String sectionTitle;

    /** 板块框左上角 x（相对页图 0~1） */
    private Double boxX;

    /** 板块框左上角 y（相对页图 0~1） */
    private Double boxY;

    /** 板块框宽度（相对页图 0~1） */
    private Double boxW;

    /** 板块框高度（相对页图 0~1） */
    private Double boxH;

    /** 页图快照文件 id */
    private String pageImageFileId;

    /** 页图 Content-Type */
    private String pageImageContentType;

    /** 页图大小（字节） */
    private Long pageImageSize;

    /** 页图宽度（像素） */
    private Integer pageImageWidth;

    /** 页图高度（像素） */
    private Integer pageImageHeight;

    /** 板块音频快照文件 id；无音频为空 */
    private String audioFileId;

    /** 板块音频原始文件名 */
    private String audioFileName;

    /** 板块音频 Content-Type */
    private String audioContentType;

    /** 板块音频大小（字节） */
    private Long audioSize;

    /** 板块音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 板块文字快照（空串表示无文字） */
    private String textSnapshot;

    /** 板块句子快照（JSON 数组文本） */
    private String sentenceSnapshot;

    /** 是否选读：0 否，1 是 */
    private Integer readEnabled;

    /** 是否选背：0 否，1 是 */
    private Integer reciteEnabled;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除标记：0 正常，1 删除 */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;

    public AssignmentSectionEntity() {
        this.readEnabled = 0;
        this.reciteEnabled = 0;
        this.deleted = 0;
    }
}
