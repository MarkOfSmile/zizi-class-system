package cn.fish.cloud.classbuddy.webapp.storage.controller;

import cn.fish.cloud.classbuddy.core.file.migration.StorageMigrationCoreService;
import cn.fish.cloud.classbuddy.core.file.migration.StorageMigrationResult;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.webapp.storage.entity.MigrateStorageRequest;
import cn.fish.cloud.classbuddy.webapp.storage.entity.MigrateStorageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 存量文件迁移接口；默认关闭，需开启 {@code serva.file.migration-enabled}。
 */
@RestController
@RequestMapping("/api/v1/internal/storage")
@RequiredArgsConstructor
public class StorageMigrationController extends BaseController {

    private final StorageMigrationCoreService storageMigrationCoreService;

    /**
     * 把源目录下的普通文件迁移到当前存储实现。
     *
     * @param request 迁移请求
     * @return 迁移结果
     */
    @PostMapping("/migrate")
    public ResponseResult<MigrateStorageResponse> migrate(@RequestBody MigrateStorageRequest request) {
        StorageMigrationResult migration = storageMigrationCoreService.migrate(request.getSourceDir());
        return result(new MigrateStorageResponse(migration.migrated(), migration.skipped(), migration.failed()));
    }
}
