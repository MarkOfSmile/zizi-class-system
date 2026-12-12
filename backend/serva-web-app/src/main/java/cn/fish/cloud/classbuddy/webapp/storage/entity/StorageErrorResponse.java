package cn.fish.cloud.classbuddy.webapp.storage.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 存储签名端点的错误响应：HTTP 状态区分错误类别，正文只保留错误码与提示。
 */
@Getter
@Setter
public class StorageErrorResponse {

    /** 业务错误码 */
    private String code;

    /** 面向用户的提示 */
    private String message;

    /**
     * 构造空响应；字段由转换器填充。
     */
    public StorageErrorResponse() {
    }

    /**
     * 以错误码与提示构造响应。
     *
     * @param code    业务错误码
     * @param message 面向用户的提示
     */
    public StorageErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
