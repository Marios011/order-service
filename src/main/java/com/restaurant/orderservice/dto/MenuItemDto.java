package com.restaurant.orderservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

public class MenuItemDto {

    private Long id;
    private String name;
    private double price;
    private String category;
    @JsonProperty("available")
    @JsonAlias("isAvailable")
    private Boolean available;


    public MenuItemDto(){}


    public Long  getId() {
        return id;
    }


    public void setId(Long id) {
        this.id = id;
    }


    public String getName() {
        return name;
    }


    public void setName(String name) {
        this.name = name;
    }


    public double getPrice() {
        return price;
    }


    public void setPrice(double price) {
        this.price = price;
    }


    public String getCategory() {
        return category;
    }


    public void setCategory(String category) {
        this.category = category;
    }

    public Boolean getAvailable() {
        return available;
    }

    public boolean isAvailable() {
        return !Boolean.FALSE.equals(available);
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }


}
