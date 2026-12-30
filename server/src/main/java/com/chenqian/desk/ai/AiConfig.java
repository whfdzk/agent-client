package com.chenqian.desk.ai;

import com.chenqian.desk.config.AppProps;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class AiConfig {

    @Bean
    public ChatModel chatModel(AppProps props, TokenCounter counter) {
        if (props.ai().ready()) {
            log.info("AI 用真模型：{}", props.ai().model());
            return new HttpChatModel(props.ai(), counter);
        }
        log.info("AI 没有配齐地址、模型名和密钥，用本地假模型（演示模式）");
        return new DemoChatModel(counter);
    }
}
