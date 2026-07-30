package com.example.complaints.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Zapasowy ewaluator działający bez Claude API - pozwala uruchomić i przetestować
 * aplikację offline (np. w CI). Świadomie zachowawczy: wszystko, co nie wygląda
 * na jednoznaczną wadę produktu, trafia do człowieka.
 */
public class HeuristicReasonEvaluator implements ReasonEvaluator {

    private static final int MIN_MEANINGFUL_LENGTH = 15;

    private static final List<String> DEFECT_KEYWORDS = List.of(
            "uszkodz", "wadliw", "wada", "nie dziala", "nie działa", "niedziala", "zepsu",
            "pęk", "pek", "rozbit", "stłuczon", "stluczon", "niekompletn", "brakuje",
            "niezgodn", "inny produkt", "nie ten", "defekt", "usterk", "przecieka", "rysa", "zarysowan");

    private static final List<String> REMORSE_KEYWORDS = List.of(
            "rozmyśliłem", "rozmyslilem", "nie podoba", "nie chcę", "nie chce",
            "znalazłem taniej", "znalazlem taniej", "zmieniłem zdanie", "zmienilem zdanie",
            "niepotrzebn", "pomyłkowo zamówi", "pomylkowo zamowi");

    @Override
    public String name() {
        return "heuristic-evaluator";
    }

    @Override
    public ReasonAssessment evaluate(ComplaintCase complaintCase) {
        List<String> trace = new ArrayList<>();
        String reason = complaintCase.reason() == null ? "" : complaintCase.reason().toLowerCase(Locale.ROOT);
        trace.add("START: ocena heurystyczna (tryb bez Claude API)");

        if (reason.isBlank() || reason.length() < MIN_MEANINGFUL_LENGTH) {
            trace.add("REGUŁA: powód zbyt krótki (%d znaków)".formatted(reason.length()));
            return ReasonAssessment.escalate("INSUFFICIENT_REASON",
                    "Powód reklamacji jest zbyt ogólny, aby ocenić go automatycznie.", trace);
        }

        String remorse = firstMatch(reason, REMORSE_KEYWORDS);
        if (remorse != null) {
            trace.add("REGUŁA: wykryto znamiona zwrotu, nie wady (fraza: '%s')".formatted(remorse));
            return ReasonAssessment.escalate("BUYERS_REMORSE",
                    "Powód wskazuje na zmianę zdania, a nie wadę produktu.", trace);
        }

        String defect = firstMatch(reason, DEFECT_KEYWORDS);
        if (defect != null) {
            trace.add("REGUŁA: wykryto opis wady produktu (fraza: '%s')".formatted(defect));
            trace.add("DECISION: APPROVE");
            return new ReasonAssessment(AgentDecision.APPROVE, "PRODUCT_DEFECT",
                    "Powód opisuje wadę lub uszkodzenie produktu - reklamacja zasadna.", 0.7, trace);
        }

        trace.add("REGUŁA: brak dopasowania do znanych wzorców - decyzja zachowawcza");
        return ReasonAssessment.escalate("OTHER",
                "Powód nie pasuje do znanych wzorców - wymagana ocena człowieka.", trace);
    }

    private static String firstMatch(String reason, List<String> keywords) {
        return keywords.stream().filter(reason::contains).findFirst().orElse(null);
    }
}
