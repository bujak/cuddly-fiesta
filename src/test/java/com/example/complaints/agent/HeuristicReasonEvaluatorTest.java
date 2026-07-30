package com.example.complaints.agent;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class HeuristicReasonEvaluatorTest {

    private final HeuristicReasonEvaluator evaluator = new HeuristicReasonEvaluator();

    @Test
    void akceptujeOpisWadyProduktu() {
        ReasonAssessment assessment = evaluate("Ekspres jest uszkodzony, przecieka woda przy każdym parzeniu");

        assertThat(assessment.decision()).isEqualTo(AgentDecision.APPROVE);
        assertThat(assessment.category()).isEqualTo("PRODUCT_DEFECT");
        assertThat(assessment.trace()).isNotEmpty();
    }

    @Test
    void kierujeDoCzlowiekaGdyPowodToZmianaZdania() {
        ReasonAssessment assessment = evaluate("Rozmyśliłem się, produkt jest sprawny ale go nie potrzebuję");

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("BUYERS_REMORSE");
    }

    @Test
    void kierujeDoCzlowiekaGdyPowodJestZbytKrotki() {
        ReasonAssessment assessment = evaluate("zle");

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("INSUFFICIENT_REASON");
    }

    @Test
    void kierujeDoCzlowiekaGdyPowodNieDotyczyZnanychWzorcow() {
        ReasonAssessment assessment = evaluate("Chciałbym porozmawiać o warunkach dostawy w moim regionie");

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("OTHER");
    }

    private ReasonAssessment evaluate(String reason) {
        return evaluator.evaluate(new ComplaintCase(
                "ORD-1001", new BigDecimal("500.00"), reason, LocalDate.now().minusDays(3), 3));
    }
}
