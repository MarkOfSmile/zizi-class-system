package cn.fish.cloud.classbuddy.webapp.summary.entity;

import cn.fish.cloud.classbuddy.webapp.homework.entity.SentenceResultResponse;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 周汇总详情中的读/背任务响应。
 */
@Getter
@Setter
public class SummaryTaskResponse {

    /** 状态 */
    private Integer status;

    /** 逐句结果 */
    private List<SentenceResultResponse> sentences = new ArrayList<>();
}
