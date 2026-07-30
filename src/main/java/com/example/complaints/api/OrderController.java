package com.example.complaints.api;

import com.example.complaints.domain.CustomerOrder;
import com.example.complaints.repository.CustomerOrderRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Podgląd zamówień demonstracyjnych - ułatwia ręczne testowanie API
 * (numery zamówień, na których operuje agent).
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final CustomerOrderRepository orders;

    public OrderController(CustomerOrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<CustomerOrder> list() {
        return orders.findAll();
    }
}
