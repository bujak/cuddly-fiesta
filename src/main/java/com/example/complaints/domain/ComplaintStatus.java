package com.example.complaints.domain;

/**
 * Stan rozpatrzenia reklamacji.
 */
public enum ComplaintStatus {

    /** Reklamacja zaakceptowana (przez reguły automatyczne, agenta lub człowieka). */
    APPROVED,

    /** Reklamacja odrzucona - decyzja zarezerwowana dla człowieka. */
    REJECTED,

    /** Reklamacja skierowana do ręcznej weryfikacji przez pracownika. */
    PENDING_MANUAL_REVIEW
}
