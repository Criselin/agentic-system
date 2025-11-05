package com.enterprise.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(exclude = {
    com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAutoConfiguration.class
})
@EnableAsync
@EnableScheduling
public class AgenticSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgenticSystemApplication.class, args);
    }
}
