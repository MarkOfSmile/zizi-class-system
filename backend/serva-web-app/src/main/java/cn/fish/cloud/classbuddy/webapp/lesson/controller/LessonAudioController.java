package cn.fish.cloud.classbuddy.webapp.lesson.controller;

import cn.fish.cloud.classbuddy.core.lesson.LessonAudioCoreService;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioStreamDTO;
import cn.fish.cloud.classbuddy.web.controller.BaseController;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 示范音频流接口：支持 HTTP Range 拖动播放。
 */
@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
public class LessonAudioController extends BaseController {

    private static final int BUFFER_SIZE = 8192;

    private static final String RANGE_PREFIX = "bytes=";

    private final LessonAudioCoreService lessonAudioCoreService;

    /**
     * 读取示范音频；无 Range 返回 200，合法 Range 返回 206，非法 Range 返回 416。
     *
     * @param id          课文 id
     * @param rangeHeader Range 请求头，可为空
     * @param response    原始响应
     * @throws IOException 写流失败
     */
    @GetMapping("/{id}/audio")
    public void audio(@PathVariable Long id,
                      @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader,
                      HttpServletResponse response) throws IOException {
        AudioStreamDTO stream = lessonAudioCoreService.openStream(id);
        try (InputStream input = stream.inputStream()) {
            response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
            response.setContentType(stream.contentType());
            if (rangeHeader == null || rangeHeader.isBlank()) {
                response.setStatus(HttpServletResponse.SC_OK);
                response.setContentLengthLong(stream.length());
                copy(input, response.getOutputStream(), stream.length());
                return;
            }
            ByteRange range = parseRange(rangeHeader, stream.length());
            if (range == null) {
                writeUnsatisfiable(response, stream.length());
                return;
            }
            try {
                input.skipNBytes(range.start());
            }
            catch (EOFException e) {
                writeUnsatisfiable(response, stream.length());
                return;
            }
            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
            response.setHeader(HttpHeaders.CONTENT_RANGE,
                    "bytes " + range.start() + "-" + range.end() + "/" + stream.length());
            response.setContentLengthLong(range.contentLength());
            copy(input, response.getOutputStream(), range.contentLength());
        }
    }

    /**
     * 解析单区间 Range；多区间、格式错误或越界返回 null。
     */
    private static ByteRange parseRange(String header, long length) {
        String value = header.trim();
        if (!value.startsWith(RANGE_PREFIX)) {
            return null;
        }
        String spec = value.substring(RANGE_PREFIX.length()).trim();
        if (spec.isEmpty() || spec.indexOf(',') >= 0) {
            return null;
        }
        int dash = spec.indexOf('-');
        if (dash < 0) {
            return null;
        }
        String startPart = spec.substring(0, dash).trim();
        String endPart = spec.substring(dash + 1).trim();
        try {
            long start;
            long end;
            if (startPart.isEmpty()) {
                if (endPart.isEmpty()) {
                    return null;
                }
                long suffix = Long.parseLong(endPart);
                if (suffix <= 0) {
                    return null;
                }
                start = Math.max(0, length - suffix);
                end = length - 1;
            }
            else {
                start = Long.parseLong(startPart);
                end = endPart.isEmpty() ? length - 1 : Long.parseLong(endPart);
            }
            if (start < 0 || start >= length || end < start) {
                return null;
            }
            end = Math.min(end, length - 1);
            return new ByteRange(start, end);
        }
        catch (NumberFormatException e) {
            return null;
        }
    }

    private static void writeUnsatisfiable(HttpServletResponse response, long length) {
        response.setStatus(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
        response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes */" + length);
        response.setContentLength(0);
    }

    private static void copy(InputStream input, OutputStream output, long length) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long remaining = length;
        while (remaining > 0) {
            int read = input.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (read < 0) {
                break;
            }
            output.write(buffer, 0, read);
            remaining -= read;
        }
        output.flush();
    }

    /**
     * 单个字节区间。
     */
    private record ByteRange(long start, long end) {

        long contentLength() {
            return end - start + 1;
        }
    }
}
