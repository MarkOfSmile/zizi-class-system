package cn.fish.cloud.classbuddy.core.homework.entity;

import java.io.InputStream;

/**
 * 作业文件流业务对象（音频/书写照片共用）。
 *
 * @param inputStream 输入流，由调用方负责关闭
 * @param length      字节数
 * @param contentType 响应 Content-Type
 * @param fileName    原始文件名
 */
public record HomeworkFileStreamDTO(InputStream inputStream, long length, String contentType, String fileName) {
}
