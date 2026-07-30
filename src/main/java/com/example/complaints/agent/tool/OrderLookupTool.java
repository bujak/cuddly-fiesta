package com.example.complaints.agent.tool;

import com.anthropic.models.messages.Tool;
import com.example.complaints.domain.CustomerOrder;
import com.example.complaints.repository.CustomerOrderRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Narzędzie agenta: szczegóły zamówienia z bazy danych.
 * Pozwala zweryfikować, czy dane podane przez klienta zgadzają się z rejestrem sprzedaży.
 */
@Component
public class OrderLookupTool implements AgentTool {

    private static final String NAME = "get_order_details";

    private final CustomerOrderRepository orders;

    public OrderLookupTool(CustomerOrderRepository orders) {
        this.orders = orders;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Tool definition() {
        return Tool.builder()
                .name(NAME)
                .description("""
                        Zwraca szczegóły zamówienia z systemu sprzedaży: produkt, rzeczywistą kwotę,
                        datę zakupu, datę dostawy i status zamówienia. Użyj, aby zweryfikować dane
                        podane przez klienta (np. czy kwota i data zakupu się zgadzają) oraz aby
                        poznać charakter produktu.""")
                .inputSchema(AgentTool.objectSchema(
                        Map.of("order_number", Map.of(
                                "type", "string",
                                "description", "Numer zamówienia, np. ORD-1001")),
                        List.of("order_number")))
                .build();
    }

    @Override
    public String execute(Map<?, ?> input) {
        String orderNumber = AgentTool.stringArg(input, "order_number");
        if (orderNumber == null || orderNumber.isBlank()) {
            return "BŁĄD: wymagany parametr 'order_number'.";
        }

        Optional<CustomerOrder> found = orders.findByOrderNumber(orderNumber.trim());
        if (found.isEmpty()) {
            return "Nie znaleziono zamówienia o numerze " + orderNumber
                    + ". Zamówienie nie istnieje w systemie sprzedaży.";
        }

        CustomerOrder order = found.get();
        long daysSincePurchase = ChronoUnit.DAYS.between(order.getPurchaseDate(), LocalDate.now());
        return """
                numer_zamowienia: %s
                klient: %s (id: %s)
                produkt: %s
                kwota_zamowienia_pln: %s
                data_zakupu: %s (dni temu: %d)
                data_dostawy: %s
                status_zamowienia: %s"""
                .formatted(order.getOrderNumber(),
                        order.getCustomerName(),
                        order.getCustomerId(),
                        order.getProductName(),
                        order.getAmount().toPlainString(),
                        order.getPurchaseDate(),
                        daysSincePurchase,
                        order.getDeliveryDate() == null ? "brak (nie dostarczono)" : order.getDeliveryDate(),
                        order.getOrderStatus());
    }
}
