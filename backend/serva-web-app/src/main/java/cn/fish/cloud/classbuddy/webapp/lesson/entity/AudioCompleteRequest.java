package cn.fish.cloud.classbuddy.webapp.lesson.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 登记示范音频直传结果的请求。
 */
@Getter
@Setter
public class AudioCompleteRequest {

    /** 申请上传登记时返回的凭证 */
    private String uploadToken;
}
