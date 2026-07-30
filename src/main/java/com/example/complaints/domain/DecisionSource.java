package com.example.complaints.domain;

/**
 * Kto podjął decyzję w sprawie reklamacji.
 */
public enum DecisionSource {

    /** Deterministyczne reguły biznesowe (do 100 zł i do 14 dni od zakupu). */
    AUTOMATIC_RULES,

    /** Agent AI oparty o Claude API (ocena powodu reklamacji). */
    AI_AGENT,

    /** Pracownik obsługi klienta. */
    HUMAN
}
