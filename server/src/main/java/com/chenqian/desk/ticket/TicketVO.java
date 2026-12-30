package com.chenqian.desk.ticket;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;

public record TicketVO(Long id, Long convId, Long customerId, String customerName, Long agentId, String agentName,
                       String title, String category, String risk, String reason, String status, String resolution,
                       Long dueAt, boolean overdue, Long createdAt, Long takenAt, Long doneAt,
                       JsonNode handoff, RefundVO refund) {

    public record RefundVO(Long id, String orderNo, String productName, BigDecimal amount, String reason, String status,
                           String handleNote) {}
}
