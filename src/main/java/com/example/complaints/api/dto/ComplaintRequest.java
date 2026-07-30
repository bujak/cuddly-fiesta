package com.example.complaints.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Zgłoszenie reklamacji.
 *
 * @param orderNumber  numer zamówienia
 * @param amount       kwota reklamacji w PLN
 * @param reason       powód reklamacji
 * @param purchaseDate data zakupu (ISO-8601, np. 2026-07-20)
 */
public record ComplaintRequest(

        @NotBlank(message = "numer zamówienia jest wymagany")
        String orderNumber,

        @NotNull(message = "kwota jest wymagana")
        @DecimalMin(value = "0.01", message = "kwota musi być dodatnia")
        BigDecimal amount,

        @NotBlank(message = "powód reklamacji jest wymagany")
        @Size(max = 2000, message = "powód może mieć maksymalnie 2000 znaków")
        String reason,

        @NotNull(message = "data zakupu jest wymagana")
        @PastOrPresent(message = "data zakupu nie może być z przyszłości")
        LocalDate purchaseDate) {
}
