package cn.fish.cloud.classbuddy.core.assignment.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生在某板块某模式下的全部录音与进度。
 */
@Getter
@Setter
public class AssignmentSectionRecordingsDTO {

    /** 板块快照 id */
    private Long sectionId;

    /** 模式：1 读，2 背 */
    private int mode;

    /** 该板块当前有效读次数 */
    private int readValidCount;

    /** 该板块要求的有效读次数 */
    private int readRequiredCount;

    /** 该板块读是否完成 */
    private boolean readCompleted;

    /** 该板块背是否达标 */
    private boolean recitePassed;

    /** 录音记录（最近提交在前） */
    private List<AssignmentRecordingDTO> recordings = new ArrayList<>();
}
