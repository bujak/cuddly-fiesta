package com.example.complaints.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "complaints")
public class Complaint {

    private static final String TRACE_SEPARATOR = "\n";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String orderNumber;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(nullable = false)
    private LocalDate purchaseDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ComplaintStatus status;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private DecisionSource decisionSource;

    @Column(length = 4000)
    private String justification;

    @Column(length = 64)
    private String category;

    private Double confidence;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;

    /** Ślad kolejnych kroków agenta - zapisywany jako tekst, zwracany jako lista. */
    @Column(length = 20000)
    private String agentTrace;

    protected Complaint() {
        // wymagane przez JPA
    }

    public Complaint(String orderNumber, BigDecimal amount, String reason, LocalDate purchaseDate) {
        this.orderNumber = orderNumber;
        this.amount = amount;
        this.reason = reason;
        this.purchaseDate = purchaseDate;
        this.status = ComplaintStatus.PENDING_MANUAL_REVIEW;
        this.createdAt = Instant.now();
    }

    public void decide(ComplaintStatus status,
                       DecisionSource source,
                       String justification,
                       String category,
                       Double confidence,
                       List<String> trace) {
        this.status = status;
        this.decisionSource = source;
        this.justification = justification;
        this.category = category;
        this.confidence = confidence;
        this.decidedAt = Instant.now();
        if (trace != null && !trace.isEmpty()) {
            this.agentTrace = String.join(TRACE_SEPARATOR, trace);
        }
    }

    public List<String> traceSteps() {
        if (agentTrace == null || agentTrace.isBlank()) {
            return List.of();
        }
        return List.of(agentTrace.split(TRACE_SEPARATOR));
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public ComplaintStatus getStatus() {
        return status;
    }

    public DecisionSource getDecisionSource() {
        return decisionSource;
    }

    public String getJustification() {
        return justification;
    }

    public String getCategory() {
        return category;
    }

    public Double getConfidence() {
        return confidence;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
