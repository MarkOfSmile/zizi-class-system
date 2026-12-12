package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 待批改书写数量响应。
 */
@Getter
@Setter
public class PendingWritingCountResponse {

    /** 待批改数量 */
    private long count;
}
