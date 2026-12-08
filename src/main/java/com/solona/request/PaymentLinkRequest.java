package com.solona.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.solona.domain.PaymentMethod;
import lombok.Data;

import java.util.List;

@Data
public class PaymentLinkRequest {
    private List<Long> orderIds;

    @JsonAlias("amount")
    private Long totalAmount;

    private PaymentMethod paymentMethod;
}