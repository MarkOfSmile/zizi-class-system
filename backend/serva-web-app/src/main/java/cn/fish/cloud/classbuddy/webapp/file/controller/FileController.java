package cn.fish.cloud.classbuddy.webapp.file.controller;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.errorcode.ExampleErrorCode;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.response.ResponseResult;
import cn.fish.cloud.classbuddy.web.utils.ResponseDownloadUtil;
import cn.fish.cloud.classbuddy.webapp.file.entity.FileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * 示例文件接口：上传、下载与删除。
 */
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController extends BaseController {

    private final FileCoreService fileCoreService;

    /**
     * 上传文件。
     *
     * @param file 上传文件
     * @return 文件 id
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseResult<FileResponse> upload(@RequestPart("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return result(new FileResponse(fileCoreService.upload(inputStream)));
        }
        catch (IOException e) {
            throw new BusinessException(ExampleErrorCode.FILE_READ_FAILED.getCode(),
                    ExampleErrorCode.FILE_READ_FAILED.getMessage(), e);
        }
    }

    /**
     * 下载文件。
     *
     * @param fileId   文件 id
     * @param filename 下载展示文件名
     * @return 文件流
     */
    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> download(@PathVariable String fileId,
                                             @RequestParam(required = false, defaultValue = "") String filename) {
        String downloadName = filename == null || filename.isBlank() ? fileId : filename;
        return ResponseDownloadUtil.download(fileCoreService.openInputStream(fileId), downloadName,
                MediaType.APPLICATION_OCTET_STREAM);
    }

    /**
     * 删除文件。
     *
     * @param fileId 文件 id
     * @return 空响应
     */
    @DeleteMapping("/{fileId}")
    public ResponseResult<Void> delete(@PathVariable String fileId) {
        fileCoreService.delete(fileId);
        return result();
    }
}
