package cn.fish.cloud.classbuddy.file.operate;

import java.io.IOException;

/**
 * 写入临时区的内容超过登记大小。
 */
public class StorageLimitExceededException extends IOException {

    public StorageLimitExceededException(String message) {
        super(message);
    }
}
