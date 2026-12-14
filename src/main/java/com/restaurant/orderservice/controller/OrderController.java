package com.restaurant.orderservice.controller;



import com.restaurant.orderservice.dto.CreateOrderItemRequest;
import com.restaurant.orderservice.dto.PaymentRequest;
import com.restaurant.orderservice.model.OrderEntity;
import com.restaurant.orderservice.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.restaurant.orderservice.dto.CreateOrderRequest;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {

        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderEntity> createOrder(@RequestBody CreateOrderRequest request) {

        return ResponseEntity.ok(orderService.createOrder(request));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<OrderEntity> updateOrder(@PathVariable Long id, @RequestBody List<CreateOrderItemRequest> items) {
        return ResponseEntity.ok(orderService.updateOrder(id, items));
    }

    @GetMapping
    public ResponseEntity<List<OrderEntity>> getAllOrders() {

        return ResponseEntity.ok(orderService.getAllOrders());
    }

    @PutMapping("/{id}/pay")
    public ResponseEntity<OrderEntity> payOrder(@PathVariable Long id, @RequestBody PaymentRequest request) {

        return ResponseEntity.ok(orderService.payOrder(id,request.getPaymentMethod()));
    }


    @DeleteMapping("/{id}/items/{orderItemId}")
    public ResponseEntity<OrderEntity> removeItem(@PathVariable Long id, @PathVariable Long orderItemId) {

        return ResponseEntity.ok(orderService.removeItem(id, orderItemId));
    }


    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {

        orderService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }

}
