package com.restaurant.orderservice.service;


import com.restaurant.orderservice.dto.MenuItemDto;
import com.restaurant.orderservice.model.OrderEntity;
import com.restaurant.orderservice.repository.OrderRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import com.restaurant.orderservice.dto.CreateOrderRequest;
import com.restaurant.orderservice.dto.CreateOrderItemRequest;
import com.restaurant.orderservice.model.OrderItem;
import java.util.ArrayList;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate;
    private final RabbitTemplate rabbitTemplate;

    public OrderService(OrderRepository orderRepository, RestTemplate restTemplate,  RabbitTemplate rabbitTemplate) {

        this.orderRepository = orderRepository;
        this.restTemplate =  restTemplate;
        this.rabbitTemplate = rabbitTemplate;
    }

    public OrderEntity createOrder(CreateOrderRequest request) {

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order must contain at least one item.");
        }

        OrderEntity order = new OrderEntity();
        order.setTableId(request.getTableId());
        order.setStatus(request.getStatus());
        order.setPaymentMethod(request.getPaymentMethod());

        List<OrderItem> orderItems = new ArrayList<>();
        double total=0;

        for (CreateOrderItemRequest requestedItem : request.getItems()) {
            OrderItem item = buildOrderItem(requestedItem, order);
            orderItems.add(item);
            total += item.getMenuItemPrice() * item.getQuantity();
        }

        order.setItems(orderItems);
        order.setTotal(total);
        order.setTableId(request.getTableId());
        order.setTableName(request.getTable());

        OrderEntity savedOrder = orderRepository.save(order);
        rabbitTemplate.convertAndSend("order_exchange", "order_routing_key", savedOrder);
        return savedOrder;

    }


    private OrderItem buildOrderItem(CreateOrderItemRequest requestedItem, OrderEntity order) {
        if (requestedItem.getMenuItemId() == null
                || requestedItem.getQuantity() == null
                || requestedItem.getQuantity() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Each item needs a product ID and positive quantity.");
        }

        String url = "http://menu-service:8080/api/products/" + requestedItem.getMenuItemId();

        MenuItemDto menuItem;
        try {
            menuItem = restTemplate.getForObject(url, MenuItemDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found with id: " + requestedItem.getMenuItemId(), e);
        } catch (RestClientException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Error communicating with menu service", e);
        }

        if (menuItem == null || !menuItem.isAvailable()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Menu item not found or not available: " + requestedItem.getMenuItemId());
        }

        OrderItem item = new OrderItem();
        item.setMenuItemId(menuItem.getId());
        item.setMenuItemName(menuItem.getName());
        item.setMenuItemPrice(menuItem.getPrice());
        item.setQuantity(requestedItem.getQuantity());
        item.setNote(requestedItem.getNote());
        item.setOrder(order);
        return item;
    }


    @Transactional
    public OrderEntity updateOrder(Long existedOrderId, List<CreateOrderItemRequest> requestedItems) {

        OrderEntity order = orderRepository.findById(existedOrderId)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: " + existedOrderId));

        if(!isOpenStatus(order.getStatus())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order status must be Open.");
        }

        List<OrderItem> newItems = new ArrayList<>();
        for (CreateOrderItemRequest requestedItem : requestedItems) {
            newItems.add(buildOrderItem(requestedItem, order));
        }
        order.getItems().addAll(newItems);

        order.setTotal(order.getItems().stream()
                .mapToDouble(i -> i.getMenuItemPrice() * i.getQuantity())
                .sum());

        return orderRepository.save(order);
    }




    public List<OrderEntity> getAllOrders() {
        return orderRepository.findAll();
    }

    @Transactional
    public OrderEntity removeItem(Long id, Long orderItemId){

        OrderEntity order = orderRepository.findById(id)
                .orElseThrow(()-> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: " + id));

        if(!isOpenStatus(order.getStatus())){
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order status must be Open.");
        }

        boolean removed = order.getItems().removeIf(i->orderItemId.equals(i.getId()));

        if(!removed){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: " + id);
        }

        if(order.getItems().isEmpty()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order status is emty.");
        }

        order.setTotal(order.getItems().stream()
                .mapToDouble(i->i.getMenuItemPrice()*i.getQuantity())
                .sum());

        return orderRepository.save(order);

    }

    public void deleteOrder(Long id){
        orderRepository.deleteById(id);
    }

    private boolean isOpenStatus(String status) {
        return status != null && "open".equalsIgnoreCase(status.trim());
    }


    public OrderEntity payOrder(Long orderId, String paymentMethod) {

        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found with id: " + orderId));


        order.setStatus("PAID");
        order.setPaymentMethod(paymentMethod);
        return orderRepository.save(order);
    }

}
