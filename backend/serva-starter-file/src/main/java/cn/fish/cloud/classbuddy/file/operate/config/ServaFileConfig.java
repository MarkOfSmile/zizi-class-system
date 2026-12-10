package cn.fish.cloud.classbuddy.file.operate.config;

import cn.fish.cloud.classbuddy.file.util.FilePathUtil;
import cn.hutool.system.SystemUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ToString
@ConfigurationProperties(prefix = "serva.file")
public class ServaFileConfig {


    // 文件操作类
    private String type = "defaultFile";

    // 默认为系统路径可以手动配置
    private String resourcesPath = FilePathUtil.getTempPath();

    // 操作系统
    private String system = SystemUtil.OS_NAME;
}
