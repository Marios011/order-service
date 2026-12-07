package com.restaurant.orderservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import java.util.List;

public class CreateOrderRequest {

    private Long tableId;
    private String table;
    private String status;
    private double total;
    private String paymentMethod;
    private List<CreateOrderItemRequest> items;

    public CreateOrderRequest() {}

    @JsonProperty("tableName")
    public String getTable() {
        return table;
    }


    @JsonProperty("tableName")
    @JsonAlias("table")
    public void setTable(String table) {
        this.table = table;
    }

    @JsonProperty("tableId")
    public Long getTableId() {
        if (tableId != null) {
            return tableId;
        }
        if (table != null && !table.isBlank()) {
            try {
                return Long.parseLong(table);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    @JsonProperty("tableId")
    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public List<CreateOrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<CreateOrderItemRequest> items) {
        this.items = items;
    }

}
