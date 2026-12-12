package cn.fish.cloud.classbuddy.core.file.migration.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.migration.StorageMigrationCoreService;
import cn.fish.cloud.classbuddy.core.file.migration.StorageMigrationResult;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 存量文件迁移实现：目标已存在且大小一致时跳过，单个失败记入清单并继续。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageMigrationCoreServiceImpl implements StorageMigrationCoreService {

    private static final String MIGRATION_DISABLED = "存量文件迁移未开启";

    private static final String SOURCE_DIR_NOT_FOUND = "迁移目录不存在";

    private static final String SOURCE_DIR_READ_FAILED = "迁移目录读取失败";

    private final FileCoreService fileCoreService;

    private final ServaFileConfig servaFileConfig;

    @Override
    public StorageMigrationResult migrate(String sourceDir) {
        if (!servaFileConfig.isMigrationEnabled()) {
            throw new BusinessException(ExampleErrorCode.FILE_READ_FAILED.getCode(), MIGRATION_DISABLED);
        }
        List<Path> files = listFiles(resolveSourceDir(sourceDir));
        int migrated = 0;
        int skipped = 0;
        List<String> failed = new ArrayList<>();
        for (Path file : files) {
            String fileId = file.getFileName().toString();
            try {
                long size = Files.size(file);
                if (fileCoreService.exists(fileId) && fileCoreService.size(fileId) == size) {
                    skipped++;
                    continue;
                }
                try (InputStream inputStream = Files.newInputStream(file)) {
                    fileCoreService.upload(inputStream, fileId, size);
                }
                migrated++;
            }
            catch (IOException | RuntimeException e) {
                log.warn("存量文件迁移失败，file={}", file, e);
                failed.add(fileId);
            }
        }
        return new StorageMigrationResult(migrated, skipped, failed);
    }

    /**
     * 校验并解析源目录。
     */
    private static Path resolveSourceDir(String sourceDir) {
        if (sourceDir == null || sourceDir.isBlank()) {
            throw sourceDirNotFound();
        }
        Path dir;
        try {
            dir = Paths.get(sourceDir);
        }
        catch (InvalidPathException e) {
            throw sourceDirNotFound();
        }
        if (!Files.isDirectory(dir)) {
            throw sourceDirNotFound();
        }
        return dir;
    }

    /**
     * 列出目录下的普通文件，不递归子目录；按文件名排序保证结果稳定。
     */
    private static List<Path> listFiles(Path dir) {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();
        }
        catch (IOException e) {
            throw new BusinessException(ExampleErrorCode.FILE_READ_FAILED.getCode(), SOURCE_DIR_READ_FAILED, e);
        }
    }

    private static BusinessException sourceDirNotFound() {
        return new BusinessException(ExampleErrorCode.FILE_READ_FAILED.getCode(), SOURCE_DIR_NOT_FOUND);
    }
}
