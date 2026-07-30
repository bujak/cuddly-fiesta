package com.example.complaints.service;

import com.example.complaints.api.dto.ComplaintRequest;
import com.example.complaints.api.dto.ComplaintResponse;
import com.example.complaints.api.dto.ManualDecisionRequest;
import com.example.complaints.domain.ComplaintStatus;
import com.example.complaints.domain.DecisionSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ComplaintServiceTest {

    @Autowired
    private ComplaintService service;

    @Test
    void akceptujeAutomatycznieDo100ZlIDwochTygodni() {
        ComplaintResponse response = service.submit(new ComplaintRequest(
                "ORD-1002", new BigDecimal("89.90"), "Słuchawki nie łączą się z telefonem",
                LocalDate.now().minusDays(3)));

        assertThat(response.status()).isEqualTo(ComplaintStatus.APPROVED);
        assertThat(response.decisionSource()).isEqualTo(DecisionSource.AUTOMATIC_RULES);
        assertThat(response.category()).isEqualTo("AUTO_APPROVAL");
        assertThat(response.agentTrace()).isNotEmpty();
    }

    @Test
    void powyzej100ZlIdzieDoOcenyPowodu() {
        ComplaintResponse response = service.submit(new ComplaintRequest(
                "ORD-1001", new BigDecimal("1299.00"), "Ekspres jest uszkodzony i przecieka",
                LocalDate.now().minusDays(5)));

        assertThat(response.status()).isEqualTo(ComplaintStatus.APPROVED);
        assertThat(response.decisionSource()).isEqualTo(DecisionSource.AI_AGENT);
        assertThat(response.evaluatedBy()).isEqualTo("heuristic-evaluator");
    }

    @Test
    void nieodpowiedniPowodTrafiaDoCzlowieka() {
        ComplaintResponse response = service.submit(new ComplaintRequest(
                "ORD-1003", new BigDecimal("3499.00"), "Rozmyśliłem się, telewizor jest sprawny",
                LocalDate.now().minusDays(20)));

        assertThat(response.status()).isEqualTo(ComplaintStatus.PENDING_MANUAL_REVIEW);
        assertThat(response.decisionSource()).isEqualTo(DecisionSource.AI_AGENT);
        assertThat(response.category()).isEqualTo("BUYERS_REMORSE");
    }

    @Test
    void malaKwotaPoOknieCzasowymTakzeIdzieDoOceny() {
        ComplaintResponse response = service.submit(new ComplaintRequest(
                "ORD-1006", new BigDecimal("55.00"), "Rozmyśliłem się po miesiącu",
                LocalDate.now().minusDays(30)));

        assertThat(response.status()).isEqualTo(ComplaintStatus.PENDING_MANUAL_REVIEW);
        assertThat(response.decisionSource()).isEqualTo(DecisionSource.AI_AGENT);
    }

    @Test
    void czlowiekMozeRozpatrzycReklamacjeZKolejki() {
        ComplaintResponse pending = service.submit(new ComplaintRequest(
                "ORD-1003", new BigDecimal("3499.00"), "Rozmyśliłem się, telewizor jest sprawny",
                LocalDate.now().minusDays(20)));
        assertThat(pending.status()).isEqualTo(ComplaintStatus.PENDING_MANUAL_REVIEW);

        ComplaintResponse decided = service.decideManually(pending.id(),
                new ManualDecisionRequest(ComplaintStatus.REJECTED, "Brak wady produktu - zwrot poza terminem"));

        assertThat(decided.status()).isEqualTo(ComplaintStatus.REJECTED);
        assertThat(decided.decisionSource()).isEqualTo(DecisionSource.HUMAN);
        assertThat(decided.agentTrace()).anyMatch(step -> step.startsWith("HUMAN:"));
    }

    @Test
    void nieMoznaRozpatrzycDwaRazy() {
        ComplaintResponse approved = service.submit(new ComplaintRequest(
                "ORD-1002", new BigDecimal("50.00"), "Uszkodzony przewód w zestawie",
                LocalDate.now().minusDays(1)));

        assertThatThrownBy(() -> service.decideManually(approved.id(),
                new ManualDecisionRequest(ComplaintStatus.REJECTED, "próba zmiany decyzji")))
                .isInstanceOf(IllegalStateException.class);
    }
}
