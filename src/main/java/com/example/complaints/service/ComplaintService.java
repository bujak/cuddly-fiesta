package com.example.complaints.service;

import com.example.complaints.agent.AgentDecision;
import com.example.complaints.agent.ComplaintCase;
import com.example.complaints.agent.ReasonAssessment;
import com.example.complaints.agent.ReasonEvaluator;
import com.example.complaints.api.dto.ComplaintRequest;
import com.example.complaints.api.dto.ComplaintResponse;
import com.example.complaints.api.dto.ManualDecisionRequest;
import com.example.complaints.domain.Complaint;
import com.example.complaints.domain.ComplaintStatus;
import com.example.complaints.domain.DecisionSource;
import com.example.complaints.repository.ComplaintRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Orkiestracja rozpatrywania reklamacji:
 * reguły automatyczne -> (jeśli nie przechodzą) agent AI -> (jeśli niepewne) człowiek.
 */
@Service
public class ComplaintService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);

    private final ComplaintRepository complaints;
    private final AutoApprovalRules rules;
    private final ReasonEvaluator evaluator;

    public ComplaintService(ComplaintRepository complaints, AutoApprovalRules rules, ReasonEvaluator evaluator) {
        this.complaints = complaints;
        this.rules = rules;
        this.evaluator = evaluator;
    }

    @Transactional
    public ComplaintResponse submit(ComplaintRequest request) {
        Complaint complaint = new Complaint(
                request.orderNumber().trim(), request.amount(), request.reason().trim(), request.purchaseDate());

        if (rules.qualifiesForAutoApproval(request.amount(), request.purchaseDate())) {
            String detail = rules.describe(request.amount(), request.purchaseDate());
            log.info("Reklamacja {} zaakceptowana automatycznie: {}", request.orderNumber(), detail);
            complaint.decide(ComplaintStatus.APPROVED, DecisionSource.AUTOMATIC_RULES,
                    "Automatyczna akceptacja: " + detail,
                    "AUTO_APPROVAL", 1.0,
                    List.of("RULE: spełnione warunki automatycznej akceptacji (" + detail + ")"));
            return ComplaintResponse.from(complaints.save(complaint), "auto-approval-rules");
        }

        log.info("Reklamacja {} kierowana do oceny agenta ({})", request.orderNumber(), evaluator.name());
        ReasonAssessment assessment = evaluator.evaluate(toCase(request));
        applyAssessment(complaint, assessment);
        return ComplaintResponse.from(complaints.save(complaint), evaluator.name());
    }

    @Transactional(readOnly = true)
    public ComplaintResponse get(Long id) {
        return ComplaintResponse.from(findOrThrow(id), null);
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponse> list(ComplaintStatus status) {
        List<Complaint> found = status == null
                ? complaints.findAll()
                : complaints.findByStatusOrderByCreatedAtDesc(status);
        return found.stream().map(c -> ComplaintResponse.from(c, null)).toList();
    }

    /**
     * Decyzja pracownika dla reklamacji skierowanej do ręcznej weryfikacji.
     */
    @Transactional
    public ComplaintResponse decideManually(Long id, ManualDecisionRequest request) {
        Complaint complaint = findOrThrow(id);
        if (complaint.getStatus() != ComplaintStatus.PENDING_MANUAL_REVIEW) {
            throw new IllegalStateException(
                    "Reklamacja " + id + " została już rozpatrzona (status: " + complaint.getStatus() + ")");
        }

        List<String> trace = new ArrayList<>(complaint.traceSteps());
        trace.add("HUMAN: decyzja pracownika -> " + request.decision());

        complaint.decide(request.decision(), DecisionSource.HUMAN,
                request.justification(), complaint.getCategory(), null, trace);
        return ComplaintResponse.from(complaints.save(complaint), "human");
    }

    private void applyAssessment(Complaint complaint, ReasonAssessment assessment) {
        ComplaintStatus status = assessment.decision() == AgentDecision.APPROVE
                ? ComplaintStatus.APPROVED
                : ComplaintStatus.PENDING_MANUAL_REVIEW;

        complaint.decide(status, DecisionSource.AI_AGENT,
                assessment.justification(), assessment.category(), assessment.confidence(), assessment.trace());
    }

    private ComplaintCase toCase(ComplaintRequest request) {
        return new ComplaintCase(
                request.orderNumber().trim(),
                request.amount(),
                request.reason().trim(),
                request.purchaseDate(),
                rules.daysSincePurchase(request.purchaseDate()));
    }

    private Complaint findOrThrow(Long id) {
        return complaints.findById(id)
                .orElseThrow(() -> new ComplaintNotFoundException("Nie znaleziono reklamacji o id " + id));
    }

    public static class ComplaintNotFoundException extends RuntimeException {
        public ComplaintNotFoundException(String message) {
            super(message);
        }
    }
}
