package com.example.complaints.api.dto;

import com.example.complaints.domain.Complaint;
import com.example.complaints.domain.ComplaintStatus;
import com.example.complaints.domain.DecisionSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Wynik rozpatrzenia reklamacji wraz ze śladem decyzyjnym agenta.
 */
public record ComplaintResponse(Long id,
                                String orderNumber,
                                BigDecimal amount,
                                String reason,
                                LocalDate purchaseDate,
                                ComplaintStatus status,
                                DecisionSource decisionSource,
                                String evaluatedBy,
                                String category,
                                String justification,
                                Double confidence,
                                Instant createdAt,
                                Instant decidedAt,
                                List<String> agentTrace) {

    public static ComplaintResponse from(Complaint complaint, String evaluatedBy) {
        return new ComplaintResponse(
                complaint.getId(),
                complaint.getOrderNumber(),
                complaint.getAmount(),
                complaint.getReason(),
                complaint.getPurchaseDate(),
                complaint.getStatus(),
                complaint.getDecisionSource(),
                evaluatedBy,
                complaint.getCategory(),
                complaint.getJustification(),
                complaint.getConfidence(),
                complaint.getCreatedAt(),
                complaint.getDecidedAt(),
                complaint.traceSteps());
    }
}
