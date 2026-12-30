package com.chenqian.desk.chat;

import tools.jackson.databind.JsonNode;

public record MessageVO(Long id, Long convId, String sender, String senderName, String type, JsonNode content,
                        int feedback, Long at) {

    public String text() {
        return content.path("text").asString("");
    }
}
