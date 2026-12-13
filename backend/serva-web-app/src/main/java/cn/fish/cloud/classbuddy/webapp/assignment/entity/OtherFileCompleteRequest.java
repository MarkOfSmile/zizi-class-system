package cn.fish.cloud.classbuddy.webapp.assignment.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 其它作业附件直传登记请求。
 */
@Getter
@Setter
public class OtherFileCompleteRequest {

    /** 上传登记凭证 */
    private String uploadToken;
}
