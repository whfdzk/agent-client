package com.chenqian.desk.chat;

public record ConvVO(Long id, String status, String title, String lastText, Long lastAt, Long createdAt,
                     Long customerId, String customerName, Long agentId, String agentName, Long ticketId,
                     String risk, String reason, Integer rating) {}
