package cn.fish.cloud.classbuddy.webapp.file.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 文件上传响应。
 */
@Getter
@Setter
public class FileResponse {

    /** 文件 id */
    private String fileId;

    public FileResponse() {
    }

    public FileResponse(String fileId) {
        this.fileId = fileId;
    }
}
