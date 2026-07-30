package com.example.complaints.agent;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dane reklamacji przekazywane do oceny powodu.
 *
 * @param orderNumber  numer zamówienia
 * @param amount       kwota reklamacji
 * @param reason       powód podany przez klienta
 * @param purchaseDate data zakupu podana przez klienta
 * @param daysSincePurchase liczba dni od zakupu
 */
public record ComplaintCase(String orderNumber,
                            BigDecimal amount,
                            String reason,
                            LocalDate purchaseDate,
                            long daysSincePurchase) {
}
