package com.example.complaints.agent;

/**
 * Ocena powodu reklamacji, która nie kwalifikuje się do automatycznej akceptacji.
 */
public interface ReasonEvaluator {

    ReasonAssessment evaluate(ComplaintCase complaintCase);

    /** Nazwa implementacji - trafia do odpowiedzi API, żeby było widać kto decydował. */
    String name();
}
