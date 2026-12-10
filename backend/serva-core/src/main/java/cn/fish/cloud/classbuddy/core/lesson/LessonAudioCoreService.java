package cn.fish.cloud.classbuddy.core.lesson;

import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioStreamDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.TimingInput;

import java.nio.file.Path;
import java.util.List;

/**
 * 示范音频核心服务：上传转码、自动定位时间轴、手工保存时间轴与音频流读取。
 */
public interface LessonAudioCoreService {

    /**
     * 上传示范音频：保存原文件、转码为 16k WAV、自动定位每句时间并写入课文。
     *
     * @param lessonId         课文 id
     * @param sourceFile       调用方落盘的临时音频文件
     * @param originalFileName 原始文件名
     * @param contentType      原始 Content-Type
     * @param size             文件大小（字节）
     * @return 上传后的管理端课文详情与兜底估算句数
     */
    AudioUploadDTO upload(Long lessonId, Path sourceFile, String originalFileName, String contentType, long size);

    /**
     * 保存每句起止时间并重算音频就绪状态。
     *
     * @param lessonId 课文 id
     * @param timings  全部句子的时间轴
     * @return 保存后的管理端课文详情
     */
    AdminLessonDTO saveTimings(Long lessonId, List<TimingInput> timings);

    /**
     * 打开示范音频流；调用方负责关闭输入流。
     *
     * @param lessonId 课文 id
     * @return 音频流与元数据
     */
    AudioStreamDTO openStream(Long lessonId);
}
