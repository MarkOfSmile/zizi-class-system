package cn.fish.cloud.classbuddy.webapp.resource.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 资源版本号响应。
 */
@Getter
@Setter
public class ResourceVersionResponse {

    /** 资源版本号：课本、课文与句子的数据指纹（SHA-256 十六进制） */
    private String version;

    /**
     * 构造空响应；字段由 Controller 或转换器填充。
     */
    public ResourceVersionResponse() {
    }

    /**
     * 以版本号构造响应。
     *
     * @param version 资源版本号
     */
    public ResourceVersionResponse(String version) {
        this.version = version;
    }
}
