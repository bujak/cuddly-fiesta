package com.example.complaints.service;

import com.example.complaints.config.ComplaintPolicyProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Deterministyczne reguły automatycznej akceptacji reklamacji.
 * Uruchamiane przed agentem - tanie i przewidywalne, bez wywołania modelu.
 */
@Component
public class AutoApprovalRules {

    private final ComplaintPolicyProperties properties;

    public AutoApprovalRules(ComplaintPolicyProperties properties) {
        this.properties = properties;
    }

    /**
     * Reklamacja jest akceptowana automatycznie, gdy kwota nie przekracza progu
     * ORAZ zgłoszenie mieści się w oknie czasowym od daty zakupu.
     */
    public boolean qualifiesForAutoApproval(BigDecimal amount, LocalDate purchaseDate) {
        return withinAmountLimit(amount) && withinTimeLimit(purchaseDate);
    }

    public boolean withinAmountLimit(BigDecimal amount) {
        return amount != null && amount.compareTo(properties.getMaxAmount()) <= 0;
    }

    public boolean withinTimeLimit(LocalDate purchaseDate) {
        if (purchaseDate == null) {
            return false;
        }
        long days = daysSincePurchase(purchaseDate);
        return days >= 0 && days <= properties.getMaxDaysSincePurchase();
    }

    public long daysSincePurchase(LocalDate purchaseDate) {
        return ChronoUnit.DAYS.between(purchaseDate, LocalDate.now());
    }

    public String describe(BigDecimal amount, LocalDate purchaseDate) {
        return "kwota %s zł (próg %s zł), %d dni od zakupu (próg %d dni)".formatted(
                amount == null ? "-" : amount.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                properties.getMaxAmount().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                purchaseDate == null ? -1 : daysSincePurchase(purchaseDate),
                properties.getMaxDaysSincePurchase());
    }
}
