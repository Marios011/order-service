package com.restaurant.orderservice.service;


import com.restaurant.orderservice.dto.MenuItemDto;
import com.restaurant.orderservice.dto.OrderItemRequest;
import com.restaurant.orderservice.dto.CreateOrderRequest;
import com.restaurant.orderservice.dto.PaymentRequest;
import com.restaurant.orderservice.model.OrderEntity;
import com.restaurant.orderservice.model.OrderItem;
import com.restaurant.orderservice.repository.OrderRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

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

        OrderEntity order  = new OrderEntity();
        order.setTableId(Long.valueOf(request.getTable()));
        order.setStatus(request.getStatus());
        order.setTotal(request.getTotal());

        List<OrderItem> orderItems = new ArrayList<>();

        for(OrderItemRequest itemRequest : request.getItems()){
            String url ="http://localhost:9000/api/products/" + itemRequest.getMenuItemId();

            try{
                MenuItemDto menuItem = restTemplate.getForObject(url, MenuItemDto.class);

                if(menuItem == null || !menuItem.isAvailable()){
                    throw new RuntimeException("Menu item not found or not available for id: " + itemRequest.getMenuItemId());
                }

                OrderItem orderItem = new OrderItem();
                orderItem.setMenuItemId(itemRequest.getMenuItemId());
                orderItem.setQuantity(itemRequest.getQuantity());
                orderItem.setNote(itemRequest.getNote());
                orderItem.setOrder(order);

                orderItems.add(orderItem);

            }catch(HttpClientErrorException.NotFound e){
                throw new RuntimeException("Product not found with id: " + itemRequest.getMenuItemId());
            }catch(Exception e){
                throw new RuntimeException("Error in communication with menu service: " + e.getMessage());
            }


        }

        order.setItems(orderItems);

        OrderEntity savedOrder = orderRepository.save(order);
        rabbitTemplate.convertAndSend("order_exchange", "order_routing_key", savedOrder);
        return savedOrder;

    }

    public List<OrderEntity> getAllOrders() {
        return orderRepository.findAll();
    }

    public OrderEntity payOrder(Long id, PaymentRequest request) {
        OrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with id: " + id));

        order.setPaymentMethod(request.getPaymentMethod());
        order.setStatus("Paid");

        return orderRepository.save(order);
    }



    public void deleteOrder(Long id){
        orderRepository.deleteById(id);
    }


}
