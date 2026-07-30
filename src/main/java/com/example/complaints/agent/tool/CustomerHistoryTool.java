package com.example.complaints.agent.tool;

import com.anthropic.models.messages.Tool;
import com.example.complaints.domain.Complaint;
import com.example.complaints.domain.ComplaintStatus;
import com.example.complaints.domain.CustomerOrder;
import com.example.complaints.repository.ComplaintRepository;
import com.example.complaints.repository.CustomerOrderRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Narzędzie agenta: historia reklamacji klienta. Sygnał do wykrywania nadużyć
 * (np. seryjne reklamacje) oraz do potwierdzenia wiarygodności klienta.
 */
@Component
public class CustomerHistoryTool implements AgentTool {

    private static final String NAME = "get_customer_complaint_history";

    private final CustomerOrderRepository orders;
    private final ComplaintRepository complaints;

    public CustomerHistoryTool(CustomerOrderRepository orders, ComplaintRepository complaints) {
        this.orders = orders;
        this.complaints = complaints;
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
                        Zwraca historię wcześniejszych reklamacji klienta, który złożył dane zamówienie:
                        liczbę zamówień, liczbę reklamacji oraz ich rozstrzygnięcia. Użyj, aby ocenić,
                        czy klient nie składa reklamacji seryjnie (możliwe nadużycie).""")
                .inputSchema(AgentTool.objectSchema(
                        Map.of("order_number", Map.of(
                                "type", "string",
                                "description", "Numer zamówienia, którego dotyczy bieżąca reklamacja")),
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
            return "Nie znaleziono zamówienia " + orderNumber + ", więc historia klienta jest niedostępna.";
        }

        CustomerOrder order = found.get();
        List<CustomerOrder> customerOrders = orders.findByCustomerId(order.getCustomerId());
        List<String> orderNumbers = customerOrders.stream().map(CustomerOrder::getOrderNumber).toList();
        List<Complaint> history = complaints.findByOrderNumberIn(orderNumbers);

        long approved = history.stream().filter(c -> c.getStatus() == ComplaintStatus.APPROVED).count();
        long rejected = history.stream().filter(c -> c.getStatus() == ComplaintStatus.REJECTED).count();
        long pending = history.stream().filter(c -> c.getStatus() == ComplaintStatus.PENDING_MANUAL_REVIEW).count();

        StringBuilder sb = new StringBuilder();
        sb.append("klient: %s (id: %s)%n".formatted(order.getCustomerName(), order.getCustomerId()));
        sb.append("liczba_zamowien: %d%n".formatted(customerOrders.size()));
        sb.append("liczba_wczesniejszych_reklamacji: %d (zaakceptowane: %d, odrzucone: %d, w_toku: %d)%n"
                .formatted(history.size(), approved, rejected, pending));

        if (history.isEmpty()) {
            sb.append("historia: brak wcześniejszych reklamacji");
        } else {
            sb.append("historia:");
            history.forEach(c -> sb.append("%n - %s | %s zł | %s | powód: %s"
                    .formatted(c.getOrderNumber(),
                            c.getAmount().toPlainString(),
                            c.getStatus(),
                            c.getReason())));
        }
        return sb.toString();
    }
}
