package com.example.complaints.service;

import com.example.complaints.config.ComplaintPolicyProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AutoApprovalRulesTest {

    private final AutoApprovalRules rules = new AutoApprovalRules(new ComplaintPolicyProperties());

    @Test
    void akceptujeKwoteRownaProgowiWOknieCzasowym() {
        assertThat(rules.qualifiesForAutoApproval(new BigDecimal("100.00"), LocalDate.now().minusDays(14)))
                .isTrue();
    }

    @Test
    void akceptujeMalaKwoteZgloszonaDzisiaj() {
        assertThat(rules.qualifiesForAutoApproval(new BigDecimal("49.99"), LocalDate.now()))
                .isTrue();
    }

    @Test
    void odrzucaKwotePowyzejProgu() {
        assertThat(rules.qualifiesForAutoApproval(new BigDecimal("100.01"), LocalDate.now()))
                .isFalse();
    }

    @Test
    void odrzucaZgloszeniePoOknieCzasowym() {
        assertThat(rules.qualifiesForAutoApproval(new BigDecimal("50.00"), LocalDate.now().minusDays(15)))
                .isFalse();
    }

    @Test
    void liczyDniOdZakupu() {
        assertThat(rules.daysSincePurchase(LocalDate.now().minusDays(7))).isEqualTo(7);
    }
}
