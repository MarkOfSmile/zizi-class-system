package cn.fish.cloud.classbuddy.boot;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * serva 示例应用启动类。
 *
 * <p>只扫描业务与启动包，公共组件通过各 starter 的自动装配接入；
 * Mapper 只扫描继承了 {@link BaseMapper} 的接口，避免把资源访问接口误注册为 Mapper。</p>
 */
@SpringBootApplication(scanBasePackages = {
        "cn.fish.cloud.classbuddy.boot",
        "cn.fish.cloud.classbuddy.infrastructure",
        "cn.fish.cloud.classbuddy.core",
        "cn.fish.cloud.classbuddy.webapp",
        "cn.fish.cloud.classbuddy.webadmin"
})
@MapperScan(basePackages = "cn.fish.cloud.classbuddy.infrastructure.repository", markerInterface = BaseMapper.class)
public class ClassBuddyApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClassBuddyApplication.class, args);
    }
}
