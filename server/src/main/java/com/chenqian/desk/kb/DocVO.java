package com.chenqian.desk.kb;

public record DocVO(Long id, String title, String category, Long productId, String productName, String content, String status,
                    String source, Long ticketId, Long replacedBy, long hits, long chunks, Long createdAt, Long updatedAt) {}
