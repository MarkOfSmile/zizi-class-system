package cn.fish.cloud.classbuddy.webapp.storage.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 存量文件迁移响应。
 */
@Getter
@Setter
public class MigrateStorageResponse {

    /** 成功迁移的文件数 */
    private int migrated;

    /** 目标已存在且大小一致而跳过的文件数 */
    private int skipped;

    /** 迁移失败的文件名清单 */
    private List<String> failed;

    public MigrateStorageResponse() {
    }

    public MigrateStorageResponse(int migrated, int skipped, List<String> failed) {
        this.migrated = migrated;
        this.skipped = skipped;
        this.failed = failed;
    }
}
