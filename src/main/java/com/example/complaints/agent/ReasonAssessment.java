package com.example.complaints.agent;

import java.util.List;

/**
 * Wynik oceny powodu reklamacji.
 *
 * @param decision      decyzja agenta
 * @param category      kategoria powodu (np. PRODUCT_DEFECT, INSUFFICIENT_REASON)
 * @param justification uzasadnienie decyzji
 * @param confidence    pewność 0.0 - 1.0
 * @param trace         kolejne kroki agenta (wywołane narzędzia, obserwacje)
 */
public record ReasonAssessment(AgentDecision decision,
                               String category,
                               String justification,
                               double confidence,
                               List<String> trace) {

    public static ReasonAssessment escalate(String category, String justification, List<String> trace) {
        return new ReasonAssessment(AgentDecision.ESCALATE_TO_HUMAN, category, justification, 0.0, trace);
    }
}
