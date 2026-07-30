package com.example.complaints.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Zamówienie, którego dotyczy reklamacja. Źródło danych dla narzędzi agenta.
 */
@Entity
@Table(name = "customer_orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderNumber;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate purchaseDate;

    private LocalDate deliveryDate;

    @Column(nullable = false, length = 32)
    private String orderStatus;

    protected CustomerOrder() {
        // wymagane przez JPA
    }

    public CustomerOrder(String orderNumber,
                         String customerId,
                         String customerName,
                         String productName,
                         BigDecimal amount,
                         LocalDate purchaseDate,
                         LocalDate deliveryDate,
                         String orderStatus) {
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.customerName = customerName;
        this.productName = productName;
        this.amount = amount;
        this.purchaseDate = purchaseDate;
        this.deliveryDate = deliveryDate;
        this.orderStatus = orderStatus;
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public String getOrderStatus() {
        return orderStatus;
    }
}
