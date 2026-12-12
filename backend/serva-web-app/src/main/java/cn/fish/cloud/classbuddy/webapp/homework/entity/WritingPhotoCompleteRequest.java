package cn.fish.cloud.classbuddy.webapp.homework.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 书写照片直传登记请求。
 */
@Getter
@Setter
public class WritingPhotoCompleteRequest {

    /** 上传登记凭证 */
    private String uploadToken;
}
