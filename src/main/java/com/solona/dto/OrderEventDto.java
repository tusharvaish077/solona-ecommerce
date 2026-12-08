package com.solona.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderEventDto {
    private Long id;
    private List<OrderItemDto> orderItems;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OrderItemDto {
        private Long productId;
        private int quantity;
    }
}