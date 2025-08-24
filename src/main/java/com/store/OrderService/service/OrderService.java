package com.store.OrderService.service;

import com.store.OrderService.model.OrderRequest;
import com.store.OrderService.model.OrderResponse;

public interface OrderService {
    long placeOrder(OrderRequest orderRequest);

    OrderResponse getOrderDetails(long orderId);
}
