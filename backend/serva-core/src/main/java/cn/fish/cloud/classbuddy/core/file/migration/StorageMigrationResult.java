package cn.fish.cloud.classbuddy.core.file.migration;

import java.util.List;

/**
 * 存量文件迁移结果。
 *
 * @param migrated 成功迁移的文件数
 * @param skipped  目标已存在且大小一致而跳过的文件数
 * @param failed   迁移失败的文件名清单
 */
public record StorageMigrationResult(int migrated, int skipped, List<String> failed) {
}
