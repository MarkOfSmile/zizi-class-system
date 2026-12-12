package cn.fish.cloud.classbuddy.web.support;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 媒体流响应工具：支持 HTTP Range 的音频流与整文件图片流。
 *
 * <p>位于 starter-web，供各端入口共用；不包含业务概念。</p>
 */
public final class StreamResponseSupport {

    private static final int BUFFER_SIZE = 8192;

    private static final String RANGE_PREFIX = "bytes=";

    private StreamResponseSupport() {
    }

    /**
     * 写音频流：无 Range 返回 200，合法 Range 返回 206，非法 Range 返回 416。
     *
     * @param input       输入流，由调用方关闭
     * @param length      总字节数
     * @param contentType 内容类型
     * @param rangeHeader Range 请求头，可为空
     * @param response    原始响应
     * @throws IOException 写流失败
     */
    public static void writeRange(InputStream input, long length, String contentType, String rangeHeader,
                                  HttpServletResponse response) throws IOException {
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");
        response.setContentType(contentType);
        if (rangeHeader == null || rangeHeader.isBlank()) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentLengthLong(length);
            copy(input, response.getOutputStream(), length);
            return;
        }
        ByteRange range = parseRange(rangeHeader, length);
        if (range == null) {
            writeUnsatisfiable(response, length);
            return;
        }
        try {
            input.skipNBytes(range.start());
        }
        catch (EOFException e) {
            writeUnsatisfiable(response, length);
            return;
        }
        response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
        response.setHeader(HttpHeaders.CONTENT_RANGE,
                "bytes " + range.start() + "-" + range.end() + "/" + length);
        response.setContentLengthLong(range.contentLength());
        copy(input, response.getOutputStream(), range.contentLength());
    }

    /**
     * 写整文件流（图片）。
     *
     * @param input       输入流，由调用方关闭
     * @param length      字节数
     * @param contentType 内容类型
     * @param response    原始响应
     * @throws IOException 写流失败
     */
    public static void writeFile(InputStream input, long length, String contentType, HttpServletResponse response)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType(contentType);
        if (length > 0) {
            response.setContentLengthLong(length);
        }
        copy(input, response.getOutputStream(), length <= 0 ? Long.MAX_VALUE : length);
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
