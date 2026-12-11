package cn.fish.cloud.classbuddy.core.summary.entity;

import cn.fish.cloud.classbuddy.core.homework.entity.SentenceResultDTO;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总详情中单篇课文的读/背任务快照。
 */
@Getter
@Setter
public class SummaryTaskSnapshotDTO {

    /** 状态：2 已完成，1 进行中，0 未完成/未提交 */
    private Integer status;

    /** 逐句结果 */
    private List<SentenceResultDTO> sentences = new ArrayList<>();
}
