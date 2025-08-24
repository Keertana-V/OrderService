package com.store.OrderService.service;

import com.store.OrderService.entity.Order;
import com.store.OrderService.exception.CustomException;
import com.store.OrderService.external.client.PaymentService;
import com.store.OrderService.external.client.ProductService;
import com.store.OrderService.external.request.PaymentRequest;
import com.store.OrderService.external.response.PaymentResponse;
import com.store.OrderService.model.OrderRequest;
import com.store.OrderService.model.OrderResponse;
import com.store.OrderService.repository.OrderRepo;
import com.store.ProductService.model.ProductResponse;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;

@Service
@Log4j2
public class OrderServiceImpl implements OrderService{

    @Autowired
    private OrderRepo orderRepo;

    @Autowired
    private ProductService productService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RestTemplate restTemplate;

    /*
    Order Entity -> Save the data with Status Order Created
    Product Service - Block Products (Reduce the Quantity)
    Payment Service -> Payments -> Success -> COMPLETE, Else CANCELLED
     */
    @Override
    public long placeOrder(OrderRequest orderRequest) {
        log.info("Placing Order Request: {}", orderRequest);

        productService.reduceQuantity(orderRequest.getProductId(), orderRequest.getQuantity());

        log.info("Creating Order with Status CREATED");
        Order order = Order.builder()
                .totalAmount(orderRequest.getTotalAmount())
                .orderStatus("CREATED")
                .productId(orderRequest.getProductId())
                .orderDate(Instant.now())
                .quantity(orderRequest.getQuantity())
                .build();

        order = orderRepo.save(order);

        log.info("Calling Paymnet Service to complete the payment");

        PaymentRequest paymentRequest = PaymentRequest.builder()
                .orderId(order.getOrderId())
                .paymentMode(orderRequest.getPaymentMode())
                .amount(orderRequest.getTotalAmount())
                .build();

        String orderStatus = null;
        try{
            paymentService.doPayment(paymentRequest);
            log.info("Paymnet done Successfully. Changing the Order Status to PLACED");
            orderStatus = "PLACED";
        }catch(Exception e){
            log.error("Error occurred in payment. Changing order status to PAYMENT_FAILED");
            orderStatus = "FAILED";
        }
        order.setOrderStatus(orderStatus);
        orderRepo.save(order);

        log.info("Order Placed successfully with Order Id: {}", order.getOrderId());
        return order.getOrderId();
    }

    @Override
    public OrderResponse getOrderDetails(long orderId) {
        log.info("Get order details for Order Id: {}", orderId);

        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new CustomException("Order not found for the order Id: " + orderId, "NOT_FOUND", 404));

        log.info("Invoking Product service to fetch the product for id: {}", order.getProductId());
        ProductResponse productResponse = restTemplate.getForObject(
                "http://ProductService/product/" + order.getProductId(), ProductResponse.class);

        log.info("Getting payment information from the payment Service");
        PaymentResponse paymentResponse = restTemplate.getForObject(
                "http://PaymentService/payment/order/" + order.getOrderId(), PaymentResponse.class);

        OrderResponse.ProductDetails productDetails = OrderResponse.ProductDetails.builder()
                .productName(productResponse.getProductName())
                .productId(productResponse.getProductId())
                .build();

        OrderResponse.PaymentDetails paymentDetails = OrderResponse.PaymentDetails.builder()
                .paymentId(paymentResponse.getPaymentId())
                .paymentStatus(paymentResponse.getStatus())
                .paymentMode(paymentResponse.getPaymentMode())
                .paymentDate(paymentResponse.getPaymentDate())
                .build();

        OrderResponse orderResponse = OrderResponse.builder()
                .orderId(order.getOrderId())
                .orderStatus(order.getOrderStatus())
                .amount(order.getTotalAmount())
                .orderDate(order.getOrderDate())
                .productDetails(productDetails)
                .paymentDetails(paymentDetails)
                .build();

        return orderResponse;
    }
}
