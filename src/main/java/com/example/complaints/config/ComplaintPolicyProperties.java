package com.example.complaints.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * Progi automatycznej akceptacji reklamacji.
 */
@ConfigurationProperties(prefix = "complaints.auto-approval")
public class ComplaintPolicyProperties {

    /** Maksymalna kwota reklamacji akceptowanej automatycznie (włącznie). */
    private BigDecimal maxAmount = new BigDecimal("100.00");

    /** Maksymalna liczba dni od zakupu dla automatycznej akceptacji (włącznie). */
    private int maxDaysSincePurchase = 14;

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(BigDecimal maxAmount) {
        this.maxAmount = maxAmount;
    }

    public int getMaxDaysSincePurchase() {
        return maxDaysSincePurchase;
    }

    public void setMaxDaysSincePurchase(int maxDaysSincePurchase) {
        this.maxDaysSincePurchase = maxDaysSincePurchase;
    }
}
