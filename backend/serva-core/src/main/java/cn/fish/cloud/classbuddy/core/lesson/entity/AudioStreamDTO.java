package cn.fish.cloud.classbuddy.core.lesson.entity;

import java.io.InputStream;

/**
 * 示范音频流业务对象。
 *
 * @param inputStream 音频输入流，由调用方负责关闭
 * @param length      音频字节数
 * @param contentType 响应 Content-Type
 * @param fileName    原始文件名
 */
public record AudioStreamDTO(InputStream inputStream, long length, String contentType, String fileName) {
}
