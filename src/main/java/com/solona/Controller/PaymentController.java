package com.solona.Controller;

import com.razorpay.PaymentLink;
import com.solona.domain.PaymentMethod;
import com.solona.dto.OrderSummaryDto;
import com.solona.modal.PaymentOrder;
import com.solona.modal.Seller;
import com.solona.modal.SellerReport;
import com.solona.modal.User;
import com.solona.repository.PaymentOrderRepository;
import com.solona.request.PaymentLinkRequest;
import com.solona.response.ApiResponse;
import com.solona.response.PaymentLinkResponse;
import com.solona.service.PaymentService;
import com.solona.service.SellerReportService;
import com.solona.service.SellerService;
import com.solona.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserService userService;
    private final SellerService sellerService;
    private final SellerReportService sellerReportService;
    private final PaymentOrderRepository paymentOrderRepository;

    private final RestTemplate restTemplate = new RestTemplate();

    @GetMapping("/{paymentId}")
    public ResponseEntity<ApiResponse> paymentSuccessHandler(
            @PathVariable String paymentId,
            @RequestParam String paymentLinkId,
            @RequestHeader("Authorization") String jwt
    ) throws Exception {
        userService.findUserByJwtToken(jwt);

        PaymentOrder paymentOrder = paymentService.getPaymentOrderByPaymentId(paymentLinkId);

        boolean paymentSuccess = paymentService.ProcessedPaymentOrder(
                paymentOrder,
                paymentId,
                paymentLinkId
        );

        if (paymentSuccess) {
            List<Long> orderIds = paymentOrder.getOrderIds();

            if (orderIds != null && !orderIds.isEmpty()) {
                String orderServiceUrl = "http://localhost:8082/api/orders/internal/payment-success";

                ResponseEntity<OrderSummaryDto[]> orderResponse = restTemplate.postForEntity(
                        orderServiceUrl,
                        orderIds,
                        OrderSummaryDto[].class
                );

                OrderSummaryDto[] completedOrders = orderResponse.getBody();

                if (completedOrders != null) {
                    for (OrderSummaryDto orderData : completedOrders) {
                        if (orderData.getSellerId() == null) {
                            continue;
                        }

                        Seller seller = sellerService.getSellerById(orderData.getSellerId());
                        SellerReport report = sellerReportService.getSellerReport(seller);
                        report.setTotalOrders(report.getTotalOrders() + 1);
                        report.setTotalEarnings(report.getTotalEarnings() + orderData.getTotalSellingPrice());
                        report.setTotalSales(report.getTotalSales() + orderData.getTotalItem());
                        sellerReportService.updateSellerReport(report);
                    }
                }
            }
        }

        ApiResponse res = new ApiResponse();
        res.setMessage("Payment Successful");
        return new ResponseEntity<>(res, HttpStatus.OK);
    }

    @PostMapping("/create-link")
    public ResponseEntity<PaymentLinkResponse> createPaymentLink(
            @RequestHeader("X-User-Email") String email,
            @RequestBody PaymentLinkRequest req
    ) throws Exception {
        User user = userService.findUserByEmail(email);

        PaymentOrder paymentOrder = new PaymentOrder();
        paymentOrder.setAmount(req.getTotalAmount());
        paymentOrder.setUser(user);
        paymentOrder.setPaymentMethod(req.getPaymentMethod());
        paymentOrder.setOrderIds(req.getOrderIds());

        PaymentOrder savedPaymentOrder = paymentOrderRepository.save(paymentOrder);

        PaymentLinkResponse res = new PaymentLinkResponse();

        if (PaymentMethod.RAZORPAY.equals(req.getPaymentMethod())) {
            PaymentLink payment = paymentService.createRazorpayPaymentLink(
                    user,
                    savedPaymentOrder.getAmount(),
                    savedPaymentOrder.getId()
            );

            String paymentUrl = payment.get("short_url");
            String paymentUrlId = payment.get("id");

            res.setPayment_link_url(paymentUrl);
            res.setPayment_link_id(paymentUrlId);

            savedPaymentOrder.setPaymentLinkId(paymentUrlId);
            paymentOrderRepository.save(savedPaymentOrder);
        } else {
            String paymentUrl = paymentService.createStripePaymentLink(
                    user,
                    savedPaymentOrder.getAmount(),
                    savedPaymentOrder.getId()
            );
            res.setPayment_link_url(paymentUrl);
        }

        return new ResponseEntity<>(res, HttpStatus.OK);
    }
}