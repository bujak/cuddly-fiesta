package com.example.complaints.agent;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.DirectCaller;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolUseBlock;
import com.anthropic.models.messages.Usage;
import com.anthropic.services.blocking.MessageService;
import com.example.complaints.agent.tool.AgentTool;
import com.example.complaints.config.AgentProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testy pętli agentowej bez wywoływania Claude API - klient jest zamockowany,
 * więc sprawdzamy samą mechanikę: dispatch narzędzi, odczyt decyzji, obsługę błędów i limitów.
 */
class ClaudeComplaintAgentTest {

    private static final ComplaintCase CASE = new ComplaintCase(
            "ORD-1001", new BigDecimal("1299.00"), "Ekspres nie grzeje wody", LocalDate.now().minusDays(5), 5);

    private AnthropicClient client;
    private MessageService messages;
    private RecordingTool tool;
    private ClaudeComplaintAgent agent;

    @BeforeEach
    void setUp() {
        client = mock(AnthropicClient.class);
        messages = mock(MessageService.class);
        when(client.messages()).thenReturn(messages);

        tool = new RecordingTool();
        AgentProperties properties = new AgentProperties();
        properties.setMaxIterations(3);
        agent = new ClaudeComplaintAgent(client, properties, List.of(tool));
    }

    @Test
    void wykonujeNarzedzieANastepnieOdczytujeDecyzje() {
        when(messages.create(any(MessageCreateParams.class))).thenReturn(
                message(StopReason.TOOL_USE,
                        ContentBlock.ofText(text("Sprawdzę najpierw zamówienie.")),
                        ContentBlock.ofToolUse(toolUse("toolu_1", "get_order_details",
                                Map.of("order_number", "ORD-1001")))),
                message(StopReason.TOOL_USE,
                        ContentBlock.ofToolUse(toolUse("toolu_2", "submit_decision", Map.of(
                                "decision", "APPROVE",
                                "category", "PRODUCT_DEFECT",
                                "justification", "Wada potwierdzona danymi zamówienia.",
                                "confidence", 0.9)))));

        ReasonAssessment assessment = agent.evaluate(CASE);

        assertThat(assessment.decision()).isEqualTo(AgentDecision.APPROVE);
        assertThat(assessment.category()).isEqualTo("PRODUCT_DEFECT");
        assertThat(assessment.confidence()).isEqualTo(0.9);
        assertThat(tool.calls).containsExactly(Map.of("order_number", "ORD-1001"));
        assertThat(assessment.trace())
                .anyMatch(step -> step.startsWith("AGENT: Sprawdzę najpierw zamówienie"))
                .anyMatch(step -> step.startsWith("TOOL get_order_details"))
                .anyMatch(step -> step.startsWith("DECISION: APPROVE"));
        verify(messages, times(2)).create(any(MessageCreateParams.class));
    }

    @Test
    void przekazujeEskalacjeDoCzlowieka() {
        when(messages.create(any(MessageCreateParams.class))).thenReturn(
                message(StopReason.TOOL_USE,
                        ContentBlock.ofToolUse(toolUse("toolu_1", "submit_decision", Map.of(
                                "decision", "ESCALATE_TO_HUMAN",
                                "category", "SUSPECTED_ABUSE",
                                "justification", "Kwota nie zgadza się z zamówieniem.",
                                "confidence", 0.4)))));

        ReasonAssessment assessment = agent.evaluate(CASE);

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("SUSPECTED_ABUSE");
    }

    @Test
    void nieznanaDecyzjaJestTraktowanaZachowawczo() {
        when(messages.create(any(MessageCreateParams.class))).thenReturn(
                message(StopReason.TOOL_USE,
                        ContentBlock.ofToolUse(toolUse("toolu_1", "submit_decision", Map.of(
                                "decision", "REJECT",
                                "category", "OTHER",
                                "justification", "Model wymyślił własną decyzję.",
                                "confidence", 1.0)))));

        assertThat(agent.evaluate(CASE).decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
    }

    @Test
    void odmowaModeluKonczySieEskalacja() {
        when(messages.create(any(MessageCreateParams.class)))
                .thenReturn(message(StopReason.REFUSAL, ContentBlock.ofText(text(""))));

        ReasonAssessment assessment = agent.evaluate(CASE);

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("MODEL_REFUSAL");
    }

    @Test
    void bladApiKonczySieEskalacjaZamiastWyjatku() {
        when(messages.create(any(MessageCreateParams.class)))
                .thenThrow(new IllegalStateException("connection reset"));

        ReasonAssessment assessment = agent.evaluate(CASE);

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("AGENT_ERROR");
        assertThat(assessment.trace()).anyMatch(step -> step.startsWith("BŁĄD:"));
    }

    @Test
    void przekroczenieLimituObrotowKonczySieEskalacja() {
        // Model w kółko woła narzędzie i nigdy nie podejmuje decyzji.
        when(messages.create(any(MessageCreateParams.class))).thenReturn(
                message(StopReason.TOOL_USE,
                        ContentBlock.ofToolUse(toolUse("toolu_x", "get_order_details",
                                Map.of("order_number", "ORD-1001")))));

        ReasonAssessment assessment = agent.evaluate(CASE);

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.category()).isEqualTo("AGENT_INCONCLUSIVE");
        verify(messages, times(3)).create(any(MessageCreateParams.class));
    }

    @Test
    void nieznaneNarzedzieNiePrzerywaPetli() {
        when(messages.create(any(MessageCreateParams.class))).thenReturn(
                message(StopReason.TOOL_USE,
                        ContentBlock.ofToolUse(toolUse("toolu_1", "nieistniejace_narzedzie", Map.of()))),
                message(StopReason.TOOL_USE,
                        ContentBlock.ofToolUse(toolUse("toolu_2", "submit_decision", Map.of(
                                "decision", "ESCALATE_TO_HUMAN",
                                "category", "OTHER",
                                "justification", "Brak danych.",
                                "confidence", 0.1)))));

        ReasonAssessment assessment = agent.evaluate(CASE);

        assertThat(assessment.decision()).isEqualTo(AgentDecision.ESCALATE_TO_HUMAN);
        assertThat(assessment.trace()).anyMatch(step -> step.contains("nieznane narzędzie"));
    }

    private static Message message(StopReason stopReason, ContentBlock... blocks) {
        return Message.builder()
                .id("msg_test")
                .model("claude-opus-5")
                .content(List.of(blocks))
                .stopReason(stopReason)
                .stopSequence(Optional.empty())
                .container(Optional.empty())
                .stopDetails(Optional.empty())
                .usage(usage())
                .build();
    }

    /** Builder SDK wymaga jawnego ustawienia także pól opcjonalnych. */
    private static Usage usage() {
        return Usage.builder()
                .inputTokens(100)
                .outputTokens(50)
                .cacheCreation(Optional.empty())
                .cacheCreationInputTokens(Optional.empty())
                .cacheReadInputTokens(Optional.empty())
                .inferenceGeo(Optional.empty())
                .outputTokensDetails(Optional.empty())
                .serverToolUse(Optional.empty())
                .serviceTier(Optional.empty())
                .build();
    }

    private static TextBlock text(String value) {
        return TextBlock.builder().text(value).citations(List.of()).build();
    }

    private static ToolUseBlock toolUse(String id, String name, Map<String, Object> input) {
        return ToolUseBlock.builder()
                .id(id)
                .name(name)
                .input(JsonValue.from(input))
                .caller(DirectCaller.builder().build())
                .build();
    }

    /** Narzędzie testowe zapisujące otrzymane argumenty. */
    private static final class RecordingTool implements AgentTool {

        private final List<Map<?, ?>> calls = new ArrayList<>();

        @Override
        public String name() {
            return "get_order_details";
        }

        @Override
        public Tool definition() {
            return Tool.builder()
                    .name(name())
                    .description("Testowe narzędzie")
                    .inputSchema(AgentTool.objectSchema(
                            Map.of("order_number", Map.of("type", "string")), List.of("order_number")))
                    .build();
        }

        @Override
        public String execute(Map<?, ?> input) {
            calls.add(input);
            return "numer_zamowienia: ORD-1001, kwota: 1299.00, status: DELIVERED";
        }
    }
}
