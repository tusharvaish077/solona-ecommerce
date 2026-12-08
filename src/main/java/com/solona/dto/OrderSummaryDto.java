package com.solona.dto;

import lombok.Data;

@Data
public class OrderSummaryDto {
    private Long sellerId;
    private int totalSellingPrice;
    private int totalItem;
}
