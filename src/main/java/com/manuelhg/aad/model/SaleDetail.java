package com.manuelhg.aad.model;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record SaleDetail(Integer id, Integer productId, Integer quantity, BigDecimal unitPrice) {
}
