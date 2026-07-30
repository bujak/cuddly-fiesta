package com.example.complaints.config;

import com.example.complaints.domain.Complaint;
import com.example.complaints.domain.ComplaintStatus;
import com.example.complaints.domain.CustomerOrder;
import com.example.complaints.domain.DecisionSource;
import com.example.complaints.repository.ComplaintRepository;
import com.example.complaints.repository.CustomerOrderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dane demonstracyjne w bazie H2: zamówienia, po które sięgają narzędzia agenta,
 * oraz historia reklamacji jednego z klientów (sygnał możliwego nadużycia).
 */
@Configuration
@Profile("!test")
public class DemoDataInitializer {

    @Bean
    CommandLineRunner seedDemoData(CustomerOrderRepository orders, ComplaintRepository complaints) {
        return args -> {
            if (orders.count() > 0) {
                return;
            }
            LocalDate today = LocalDate.now();

            orders.saveAll(List.of(
                    new CustomerOrder("ORD-1001", "CUST-01", "Anna Kowalska", "Ekspres do kawy DeLonghi",
                            new BigDecimal("1299.00"), today.minusDays(5), today.minusDays(3), "DELIVERED"),
                    new CustomerOrder("ORD-1002", "CUST-02", "Piotr Nowak", "Słuchawki bezprzewodowe",
                            new BigDecimal("89.90"), today.minusDays(3), today.minusDays(1), "DELIVERED"),
                    new CustomerOrder("ORD-1003", "CUST-03", "Marek Wiśniewski", "Telewizor 55 cali",
                            new BigDecimal("3499.00"), today.minusDays(20), today.minusDays(16), "DELIVERED"),
                    new CustomerOrder("ORD-1004", "CUST-04", "Katarzyna Zielińska", "Kurtka zimowa",
                            new BigDecimal("459.00"), today.minusDays(10), today.minusDays(7), "DELIVERED"),
                    new CustomerOrder("ORD-1005", "CUST-04", "Katarzyna Zielińska", "Buty trekkingowe",
                            new BigDecimal("329.00"), today.minusDays(40), today.minusDays(36), "DELIVERED"),
                    new CustomerOrder("ORD-1006", "CUST-04", "Katarzyna Zielińska", "Plecak turystyczny",
                            new BigDecimal("199.00"), today.minusDays(60), today.minusDays(55), "DELIVERED"),
                    new CustomerOrder("ORD-1007", "CUST-05", "Tomasz Lewandowski", "Konsola do gier",
                            new BigDecimal("2199.00"), today.minusDays(2), null, "IN_TRANSIT")));

            // Historia klienta CUST-04 - trzy wcześniejsze reklamacje, sygnał dla agenta.
            complaints.saveAll(List.of(
                    historic("ORD-1005", new BigDecimal("329.00"), "Buty przemakają po dwóch dniach",
                            today.minusDays(30), ComplaintStatus.APPROVED, "PRODUCT_DEFECT"),
                    historic("ORD-1006", new BigDecimal("199.00"), "Nie podoba mi się kolor",
                            today.minusDays(50), ComplaintStatus.REJECTED, "BUYERS_REMORSE")));
        };
    }

    private static Complaint historic(String orderNumber,
                                      BigDecimal amount,
                                      String reason,
                                      LocalDate purchaseDate,
                                      ComplaintStatus status,
                                      String category) {
        Complaint complaint = new Complaint(orderNumber, amount, reason, purchaseDate);
        complaint.decide(status, DecisionSource.HUMAN, "Decyzja archiwalna (dane demonstracyjne)",
                category, null, List.of());
        return complaint;
    }
}
