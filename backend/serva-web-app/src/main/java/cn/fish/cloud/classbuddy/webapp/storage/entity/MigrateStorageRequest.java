package cn.fish.cloud.classbuddy.webapp.storage.entity;

import lombok.Getter;
import lombok.Setter;

/**
 * 存量文件迁移请求。
 */
@Getter
@Setter
public class MigrateStorageRequest {

    /** 源目录：迁移该目录下的普通文件，不递归子目录 */
    private String sourceDir;
}
