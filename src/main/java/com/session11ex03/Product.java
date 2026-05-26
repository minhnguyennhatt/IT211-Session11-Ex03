package com.session11ex03;

import java.math.BigDecimal;

public class Product {
    private String id;
    private String name;
    private int stockQuantity;
    private BigDecimal price;

    public Product(String id, String name, int stockQuantity, BigDecimal price) {
        this.id = id;
        this.name = name;
        this.stockQuantity = stockQuantity;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
