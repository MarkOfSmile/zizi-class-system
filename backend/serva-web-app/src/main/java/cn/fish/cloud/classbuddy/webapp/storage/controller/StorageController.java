package cn.fish.cloud.classbuddy.webapp.storage.controller;

import cn.fish.cloud.classbuddy.common.exception.BusinessException;
import cn.fish.cloud.classbuddy.core.file.FileCoreService;
import cn.fish.cloud.classbuddy.core.file.entity.StorageLinkDTO;
import cn.fish.cloud.classbuddy.file.operate.StorageLink;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import cn.fish.cloud.classbuddy.web.support.StreamResponseSupport;
import cn.fish.cloud.classbuddy.webapp.storage.entity.StorageErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;

/**
 * 本地磁盘模式的存储签名端点：以直链签名鉴权，模拟对象存储的直传与直链。
 *
 * <p>路径已登记在 {@code serva.auth.exclude-paths}，不校验登录令牌；GET 输出二进制流，
 * PUT 接收请求体，二者都不使用统一响应。错误按 HTTP 状态与错误码返回。</p>
 */
@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
public class StorageController extends BaseController {

    /** 读取令牌未携带内容类型时的兜底类型 */
    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final FileCoreService fileCoreService;

    /**
     * 按签名直链读取正式区文件；支持单区间 Range（200 / 206 / 416）。
     *
     * @param token       签名直链令牌
     * @param rangeHeader Range 请求头，可为空
     * @param response    原始响应
     * @throws IOException 写流失败
     */
    @GetMapping("/{token}")
    public void download(@PathVariable String token,
                         @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
                         HttpServletResponse response) throws IOException {
        StorageLinkDTO link = fileCoreService.parseLink(token, StorageLink.Operation.DOWNLOAD);
        try (InputStream input = fileCoreService.openInputStream(link.fileId())) {
            long length = fileCoreService.size(link.fileId());
            StreamResponseSupport.writeRange(input, length, contentTypeOf(link), rangeHeader, response);
        }
    }

    /**
     * 按签名直链把请求体写入临时区；写入量超过令牌登记的大小时中止并丢弃。
     *
     * @param token   签名直链令牌
     * @param request 原始请求
     * @throws IOException 读取请求体失败
     */
    @PutMapping("/{token}")
    public void upload(@PathVariable String token, HttpServletRequest request) throws IOException {
        StorageLinkDTO link = fileCoreService.parseLink(token, StorageLink.Operation.UPLOAD);
        long contentLength = request.getContentLengthLong();
        fileCoreService.writeByLink(link, contentLength < 0 ? null : contentLength, request.getInputStream());
    }

    /**
     * 把业务异常转换为 HTTP 状态：直链无效 403、对象不存在 404、大小不一致 413，其余 500。
     *
     * <p>二进制端点无法使用统一响应，这里就地转换并返回精简的错误体。</p>
     *
     * @param ex 业务异常
     * @return 带 HTTP 状态的错误响应
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<StorageErrorResponse> handleBusinessException(BusinessException ex) {
        HttpStatus status = switch (ex.getCode()) {
            case "13006" -> HttpStatus.FORBIDDEN;
            case "13002" -> HttpStatus.NOT_FOUND;
            case "13005" -> HttpStatus.PAYLOAD_TOO_LARGE;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return ResponseEntity.status(status).body(new StorageErrorResponse(ex.getCode(), ex.getMessage()));
    }

    private static String contentTypeOf(StorageLinkDTO link) {
        String contentType = link.contentType();
        return contentType == null || contentType.isBlank() ? DEFAULT_CONTENT_TYPE : contentType;
    }
}
