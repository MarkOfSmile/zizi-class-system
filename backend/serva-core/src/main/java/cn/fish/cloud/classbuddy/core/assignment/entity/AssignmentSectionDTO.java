package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业板块快照业务对象：页图、框、文字、句子、音频与读背开关。
 */
@Getter
@Setter
public class AssignmentSectionDTO {

    /** 作业板块快照 id */
    private Long id;

    /** 来源课文 id */
    private Long sourceLessonId;

    /** 来源课文页 id */
    private Long sourcePageId;

    /** 来源板块 id */
    private Long sourceSectionId;

    /** 作业内板块顺序（从 1 开始） */
    private int sort;

    /** 书上页码 */
    private int pageNo;

    /** 板块编号（A/B/C/D） */
    private String sectionCode;

    /** 板块标题 */
    private String sectionTitle;

    /** 课本名称 */
    private String textbookName;

    /** 单元名称 */
    private String unitName;

    /** 课文标题 */
    private String lessonTitle;

    /** 板块框左上角 x（相对页图 0~1） */
    private double boxX;

    /** 板块框左上角 y（相对页图 0~1） */
    private double boxY;

    /** 板块框宽度（相对页图 0~1） */
    private double boxW;

    /** 板块框高度（相对页图 0~1） */
    private double boxH;

    /** 是否选读 */
    private boolean readEnabled;

    /** 是否选背 */
    private boolean reciteEnabled;

    /** 板块文字快照 */
    private String text;

    /** 句子快照 */
    private List<AssignmentSentenceDTO> sentences = new ArrayList<>();

    /** 句子数量 */
    private int sentenceCount;

    /** 是否有板块音频 */
    private boolean hasAudio;

    /** 是否有完整逐句时间轴 */
    private boolean hasSentenceTiming;

    /** 板块音频签名直链 */
    private String audioUrl;

    /** 板块音频时长（毫秒） */
    private Integer audioDurationMs;

    /** 页图签名直链 */
    private String pageImageUrl;

    /** 页图宽度（像素） */
    private Integer pageImageWidth;

    /** 页图高度（像素） */
    private Integer pageImageHeight;

    /** 学生本人当前有效读次数（学生端填充，教师/内容浏览为空） */
    private Integer myReadValidCount;

    /** 学生本人读是否完成（学生端填充，教师/内容浏览为空） */
    private Boolean myReadCompleted;

    /** 学生本人背是否达标（学生端填充，教师/内容浏览为空） */
    private Boolean myRecitePassed;
}
