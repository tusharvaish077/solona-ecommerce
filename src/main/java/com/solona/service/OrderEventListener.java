package com.solona.service;


import com.solona.dto.OrderEventDto;
import com.solona.modal.Product;
import com.solona.repository.ProductRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {

    private final ProductRepository productRepository;

    @KafkaListener(topics = "order-placed-topic", groupId = "inventory-group")
    @Transactional
    public void handleOrderPlaced(OrderEventDto order) {
        log.info("Received order placed event for order ID: {}", order.getId());

        if (order.getOrderItems() == null) return;

        for (OrderEventDto.OrderItemDto item : order.getOrderItems()) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found with id: " + item.getProductId()));

            // Deduct quantity and prevent negative stock
            int updatedQuantity = product.getQuantity() - item.getQuantity();
            product.setQuantity(Math.max(0, updatedQuantity));

            productRepository.save(product);
            log.info("Successfully deducted stock for product ID: {}. Remaining quantity: {}", product.getId(), product.getQuantity());
        }
    }
}
