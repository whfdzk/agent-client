package com.chenqian.desk.shop;

import java.math.BigDecimal;

public record OrderVO(Long id, String orderNo, String productName, String model, BigDecimal amount, String status,
                      String statusText, String expressCompany, String expressNo, String expressStep,
                      Long paidAt, Long shippedAt, Long signedAt, boolean refundable) {}
