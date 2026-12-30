package com.chenqian.desk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/** application.yml 里 app 开头的配置 */
@ConfigurationProperties(prefix = "app")
public record AppProps(
        String shopName,
        String botName,
        Map<String, Integer> versions,
        Gateway gateway,
        Ai ai) {

    public record Gateway(int heartbeatSeconds) {}

    public record Ai(String baseUrl, String model, String apiKey, String cheapModel, String embedModel) {
        /** 三样配齐了才用真模型 */
        public boolean ready() {
            return !baseUrl.isBlank() && !model.isBlank() && !apiKey.isBlank();
        }
    }
}
