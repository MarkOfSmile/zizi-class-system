package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 教师查看学生作业时的板块进度与录音列表。
 */
@Getter
@Setter
public class TeacherAssignmentSectionDTO {

    /** 作业板块快照 id */
    private Long id;

    /** 书上页码 */
    private int pageNo;

    /** 板块编号（A/B/C/D） */
    private String sectionCode;

    /** 板块标题 */
    private String sectionTitle;

    /** 是否选读 */
    private boolean readEnabled;

    /** 是否选背 */
    private boolean reciteEnabled;

    /** 当前有效读次数 */
    private int readValidCount;

    /** 作业要求的读有效次数 */
    private int readRequiredCount;

    /** 读是否完成 */
    private boolean readCompleted;

    /** 背是否达标 */
    private boolean recitePassed;

    /** 该板块的全部录音，最近提交在前 */
    private List<AssignmentRecordingDTO> recordings = new ArrayList<>();
}
