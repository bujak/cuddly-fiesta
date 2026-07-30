package com.example.complaints.api.dto;

import com.example.complaints.domain.ComplaintStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Decyzja pracownika dla reklamacji w kolejce ręcznej weryfikacji.
 *
 * @param decision      APPROVED albo REJECTED
 * @param justification uzasadnienie decyzji
 */
public record ManualDecisionRequest(

        @NotNull(message = "decyzja jest wymagana")
        ComplaintStatus decision,

        @NotBlank(message = "uzasadnienie jest wymagane")
        String justification) {

    public ManualDecisionRequest {
        if (decision == ComplaintStatus.PENDING_MANUAL_REVIEW) {
            throw new IllegalArgumentException("decyzja musi być APPROVED albo REJECTED");
        }
    }
}
