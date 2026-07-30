package com.example.complaints.agent;

/**
 * Decyzja, jaką może podjąć agent. Odrzucenie reklamacji nie należy do jego kompetencji -
 * wątpliwe przypadki trafiają do człowieka.
 */
public enum AgentDecision {

    /** Powód reklamacji jest zasadny - akceptujemy. */
    APPROVE,

    /** Powód nieodpowiedni, niejasny lub podejrzany - do decyzji człowieka. */
    ESCALATE_TO_HUMAN
}
