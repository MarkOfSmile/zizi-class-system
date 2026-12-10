package cn.fish.cloud.classbuddy.core.file.impl;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

/**
 * 文件核心服务实现。
 */
@Service
@RequiredArgsConstructor
public class FileCoreServiceImpl implements FileCoreService {

    private final ServaFile servaFile;

    @Override
    public String upload(InputStream inputStream) {
        if (inputStream == null) {
            throw ExampleErrorCode.FILE_EMPTY.toException();
        }
        return servaFile.upload(inputStream);
    }

    @Override
    public boolean exists(String fileId) {
        return servaFile.exists(fileId);
    }

    @Override
    public InputStream openInputStream(String fileId) {
        if (fileId == null || !servaFile.exists(fileId)) {
            throw ExampleErrorCode.FILE_NOT_FOUND.toException();
        }
        try {
            return servaFile.getInputStream(fileId);
        }
        catch (IOException e) {
            throw new BusinessException(ExampleErrorCode.FILE_READ_FAILED.getCode(),
                    ExampleErrorCode.FILE_READ_FAILED.getMessage(), e);
        }
    }

    @Override
    public void delete(String fileId) {
        if (fileId == null || !servaFile.exists(fileId)) {
            throw ExampleErrorCode.FILE_NOT_FOUND.toException();
        }
        servaFile.delete(fileId);
    }
}
