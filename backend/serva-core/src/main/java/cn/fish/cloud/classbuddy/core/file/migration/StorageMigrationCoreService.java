package cn.fish.cloud.classbuddy.core.file.migration;

/**
 * 存量文件迁移：把本地目录下的普通文件按原文件名写入当前存储实现。
 *
 * <p>用于从本地磁盘切换到对象存储；不递归子目录，不删除源文件，可重复执行。</p>
 */
public interface StorageMigrationCoreService {

    /**
     * 迁移源目录下的普通文件。
     *
     * @param sourceDir 源目录
     * @return 迁移结果
     */
    StorageMigrationResult migrate(String sourceDir);
}
