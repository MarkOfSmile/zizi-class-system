package cn.fish.cloud.classbuddy.core.lesson;

import cn.fish.cloud.classbuddy.core.file.entity.UploadGrantDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AdminLessonDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioLinkDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.AudioUploadDTO;
import cn.fish.cloud.classbuddy.core.lesson.entity.TimingInput;

import java.util.List;

/**
 * 示范音频核心服务：直传登记、转码定位、手工保存时间轴与读取直链。
 */
public interface LessonAudioCoreService {

    /**
     * 申请示范音频的上传登记：校验格式与大小，返回凭证与直传地址。
     *
     * @param lessonId    课文 id
     * @param fileName    原始文件名
     * @param contentType 原始 Content-Type
     * @param size        文件大小（字节）
     * @param issuer      签发人用户 id
     * @return 上传登记凭证与直传地址
     */
    UploadGrantDTO requestUpload(Long lessonId, String fileName, String contentType, long size, Long issuer);

    /**
     * 登记直传的示范音频：校验凭证并转正，转码为 16k WAV、自动定位每句时间并写入课文。
     *
     * @param lessonId    课文 id
     * @param uploadToken 上传登记凭证
     * @param user        当前用户 id，须与凭证签发人一致
     * @return 登记后的管理端课文详情与兜底估算句数
     */
    AudioUploadDTO completeUpload(Long lessonId, String uploadToken, Long user);

    /**
     * 保存每句起止时间并重算音频就绪状态。
     *
     * @param lessonId 课文 id
     * @param timings  全部句子的时间轴
     * @return 保存后的管理端课文详情
     */
    AdminLessonDTO saveTimings(Long lessonId, List<TimingInput> timings);

    /**
     * 签发示范音频的读取直链；音频未就绪时抛 15012。
     *
     * @param lessonId 课文 id
     * @return 音频版本、直链与元数据
     */
    AudioLinkDTO audioLink(Long lessonId);
}
