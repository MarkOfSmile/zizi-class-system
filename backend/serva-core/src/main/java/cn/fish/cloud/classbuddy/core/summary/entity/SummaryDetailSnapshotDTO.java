package cn.fish.cloud.classbuddy.core.summary.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总行的详情快照：听/读/背。
 */
@Getter
@Setter
public class SummaryDetailSnapshotDTO {

    /** 本周作业详情 */
    private List<SummaryHomeworkSnapshotDTO> homeworks = new ArrayList<>();
}
