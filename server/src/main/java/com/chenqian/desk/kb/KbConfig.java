package com.chenqian.desk.kb;

import com.chenqian.desk.config.AppProps;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KbConfig {

    @Bean
    public Embedder embedder(AppProps props) {
        boolean real = props.ai().ready() && !props.ai().embedModel().isBlank();
        return real ? new HttpEmbedder(props.ai()) : new LocalEmbedder();
    }
}
