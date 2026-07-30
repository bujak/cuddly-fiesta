package com.example.complaints.agent.tool;

import com.anthropic.models.messages.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Narzędzie agenta: wyciąg z regulaminu reklamacji. Dzięki temu zasady można zmienić
 * bez modyfikowania promptu systemowego, a agent sam sięga po właściwy fragment.
 */
@Component
public class PolicyLookupTool implements AgentTool {

    private static final String NAME = "get_complaint_policy";

    private static final Map<String, String> POLICY = Map.of(
            "AUTO_APPROVAL", """
                    Reklamacje do 100 zł włącznie, zgłoszone w ciągu 14 dni od zakupu, są akceptowane
                    automatycznie bez oceny powodu. Powyżej tego progu wymagana jest ocena powodu.""",
            "PRODUCT_DEFECT", """
                    Wada fabryczna, uszkodzenie produktu, produkt niedziałający lub niezgodny z opisem
                    to zasadne powody reklamacji. Akceptujemy je niezależnie od kwoty, o ile opis jest
                    konkretny i spójny z danymi zamówienia.""",
            "SHIPPING_DAMAGE", """
                    Uszkodzenie w transporcie jest zasadnym powodem reklamacji, pod warunkiem że
                    zamówienie zostało dostarczone. Jeśli zamówienie nie ma daty dostawy, sprawę
                    kieruj do człowieka.""",
            "BUYERS_REMORSE", """
                    Zmiana zdania, brak potrzeby, znalezienie tańszej oferty czy 'nie podoba mi się'
                    nie są wadami produktu. To zwrot, nie reklamacja - kieruj do człowieka.""",
            "INSUFFICIENT_REASON", """
                    Powód zbyt ogólny lub pusty (np. 'zła jakość', 'nie chcę', kilka znaków bez treści)
                    nie pozwala na automatyczną decyzję - kieruj do człowieka.""",
            "SUSPECTED_ABUSE", """
                    Sygnały nadużycia: wysoka kwota przy ogólnikowym powodzie, niezgodność danych
                    z zamówieniem, seria wcześniejszych reklamacji tego samego klienta, reklamacja
                    zamówienia nieistniejącego lub niedostarczonego. Kieruj do człowieka.""",
            "HIGH_VALUE", """
                    Reklamacje powyżej 2000 zł zawsze wymagają akceptacji człowieka, nawet jeśli
                    powód wygląda na zasadny.""");

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public Tool definition() {
        return Tool.builder()
                .name(NAME)
                .description("""
                        Zwraca fragment regulaminu reklamacji dla wskazanego tematu. Użyj, aby sprawdzić
                        obowiązujące zasady zanim podejmiesz decyzję.""")
                .inputSchema(AgentTool.objectSchema(
                        Map.of("topic", Map.of(
                                "type", "string",
                                "enum", List.copyOf(POLICY.keySet()),
                                "description", "Temat regulaminu")),
                        List.of("topic")))
                .build();
    }

    @Override
    public String execute(Map<?, ?> input) {
        String topic = AgentTool.stringArg(input, "topic");
        if (topic == null || topic.isBlank()) {
            return "BŁĄD: wymagany parametr 'topic'. Dostępne: " + String.join(", ", POLICY.keySet());
        }
        String entry = POLICY.get(topic.trim().toUpperCase());
        if (entry == null) {
            return "Brak zapisu regulaminu dla tematu '" + topic + "'. Dostępne tematy: "
                    + String.join(", ", POLICY.keySet());
        }
        return entry;
    }
}
