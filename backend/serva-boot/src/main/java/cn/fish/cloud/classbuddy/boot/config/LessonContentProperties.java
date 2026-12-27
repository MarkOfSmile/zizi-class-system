package cn.fish.cloud.classbuddy.boot.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 教材内容读取配置：provider 与本地导入目录。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "serva.lesson-content")
public class LessonContentProperties {

    /** 内容读取实现：textbook（默认，读取教材库）/ unconfigured / fixture / local-pep */
    private String provider = "textbook";

    /** local-pep 页图与音频所在目录 */
    private String localPath = "./data/pep/g3-vol1";
}
