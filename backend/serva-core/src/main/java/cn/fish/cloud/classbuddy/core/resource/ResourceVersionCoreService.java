package cn.fish.cloud.classbuddy.core.resource;

/**
 * 资源版本核心服务：用数据指纹表示课本、课文与句子的整体版本。
 *
 * <p>客户端据此判断本地文字缓存与示范音频缓存是否仍然有效；任一内容变化版本即变化。</p>
 */
public interface ResourceVersionCoreService {

    /**
     * 计算当前资源版本号。
     *
     * <p>指纹由未删除课本（id、更新时间）、课文（id、更新时间、音频文件 id）与句子
     * （id、更新时间）按 id 升序拼接后取 SHA-256 得到；空库返回同样的稳定值。</p>
     *
     * @return 资源版本号（SHA-256 十六进制字符串）
     */
    String currentVersion();
}
