package com.example.complaints.agent;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.MessageParam;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import com.anthropic.models.messages.Tool;
import com.anthropic.models.messages.ToolResultBlockParam;
import com.anthropic.models.messages.ToolUseBlock;
import com.example.complaints.agent.tool.AgentTool;
import com.example.complaints.config.AgentProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Agent oceniający powód reklamacji przy pomocy Claude API.
 *
 * <p>Realizuje klasyczną pętlę agentową: model dostaje zestaw narzędzi, sam decyduje
 * których i ile razy użyć, a aplikacja wykonuje je lokalnie i zwraca wyniki. Pętla kończy się,
 * gdy model wywoła narzędzie {@code submit_decision} (albo gdy wyczerpie się limit obrotów).
 */
public class ClaudeComplaintAgent implements ReasonEvaluator {

    private static final Logger log = LoggerFactory.getLogger(ClaudeComplaintAgent.class);

    private static final String SUBMIT_DECISION = "submit_decision";
    private static final int TRACE_VALUE_LIMIT = 400;

    private static final String SYSTEM_PROMPT = """
            Jesteś agentem obsługi reklamacji w polskim sklepie internetowym. Twoim zadaniem jest ocena,
            czy powód reklamacji podany przez klienta jest zasadny.

            Zasady:
            1. Reklamacje do 100 zł zgłoszone w ciągu 14 dni od zakupu są akceptowane automatycznie
               przez system - nie trafiają do Ciebie. Ty oceniasz wyłącznie pozostałe przypadki.
            2. Zanim zdecydujesz, zbierz fakty za pomocą dostępnych narzędzi: sprawdź zamówienie,
               historię reklamacji klienta oraz właściwy fragment regulaminu. Nie zgaduj.
            3. Akceptuj (APPROVE), gdy powód opisuje realną wadę produktu, uszkodzenie w transporcie,
               produkt niezgodny z zamówieniem lub inną okoliczność objętą regulaminem, a dane klienta
               są spójne z zamówieniem.
            4. Kieruj do człowieka (ESCALATE_TO_HUMAN), gdy powód jest nieodpowiedni, ogólnikowy,
               niezwiązany z wadą produktu (np. zmiana zdania), gdy dane nie zgadzają się z zamówieniem,
               gdy widzisz sygnały nadużycia lub gdy po prostu nie masz pewności.
            5. Nie odrzucasz reklamacji samodzielnie - odrzucenie jest decyzją człowieka.
            6. W razie wątpliwości wybieraj ESCALATE_TO_HUMAN.

            Zakończ pracę wywołaniem narzędzia submit_decision z uzasadnieniem po polsku.
            Nie kończ tury bez wywołania submit_decision.""";

    private final AnthropicClient client;
    private final AgentProperties properties;
    private final Map<String, AgentTool> tools;

    public ClaudeComplaintAgent(AnthropicClient client, AgentProperties properties, List<AgentTool> tools) {
        this.client = client;
        this.properties = properties;
        this.tools = tools.stream().collect(Collectors.toMap(
                AgentTool::name, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    @Override
    public String name() {
        return "claude-agent(" + properties.getModel() + ")";
    }

    @Override
    public ReasonAssessment evaluate(ComplaintCase complaintCase) {
        List<String> trace = new ArrayList<>();
        List<MessageParam> conversation = new ArrayList<>();
        conversation.add(MessageParam.builder()
                .role(MessageParam.Role.USER)
                .content(renderCase(complaintCase))
                .build());

        trace.add("START: ocena reklamacji %s na kwotę %s zł (model: %s)"
                .formatted(complaintCase.orderNumber(), complaintCase.amount().toPlainString(), properties.getModel()));

        try {
            for (int iteration = 1; iteration <= properties.getMaxIterations(); iteration++) {
                Message response = client.messages().create(buildParams(conversation));

                if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
                    trace.add("AGENT: model odmówił odpowiedzi (stop_reason=refusal)");
                    return ReasonAssessment.escalate("MODEL_REFUSAL",
                            "Model odmówił oceny tej reklamacji - wymagana decyzja człowieka.", trace);
                }

                conversation.add(response.toParam());

                List<ToolUseBlock> toolCalls = new ArrayList<>();
                for (ContentBlock block : response.content()) {
                    block.text().ifPresent(text -> {
                        if (!text.text().isBlank()) {
                            trace.add("AGENT: " + collapse(text.text()));
                        }
                    });
                    block.toolUse().ifPresent(toolCalls::add);
                }

                if (toolCalls.isEmpty()) {
                    trace.add("AGENT: zakończył turę bez wywołania submit_decision (obrót " + iteration + ")");
                    conversation.add(MessageParam.builder()
                            .role(MessageParam.Role.USER)
                            .content("Nie podjąłeś decyzji. Wywołaj teraz narzędzie " + SUBMIT_DECISION + ".")
                            .build());
                    continue;
                }

                // Jeśli model podjął decyzję, kończymy - pozostałe wywołania są już nieistotne.
                for (ToolUseBlock call : toolCalls) {
                    if (SUBMIT_DECISION.equals(call.name())) {
                        return readDecision(call, trace);
                    }
                }

                List<ContentBlockParam> results = new ArrayList<>();
                for (ToolUseBlock call : toolCalls) {
                    results.add(runTool(call, trace));
                }
                conversation.add(MessageParam.builder()
                        .role(MessageParam.Role.USER)
                        .contentOfBlockParams(results)
                        .build());
            }

            trace.add("STOP: przekroczono limit %d obrotów pętli agentowej".formatted(properties.getMaxIterations()));
            return ReasonAssessment.escalate("AGENT_INCONCLUSIVE",
                    "Agent nie podjął decyzji w wyznaczonym limicie kroków - wymagana decyzja człowieka.", trace);

        } catch (RuntimeException e) {
            log.error("Błąd wywołania Claude API dla reklamacji zamówienia {}", complaintCase.orderNumber(), e);
            trace.add("BŁĄD: " + e.getClass().getSimpleName() + " - " + collapse(String.valueOf(e.getMessage())));
            return ReasonAssessment.escalate("AGENT_ERROR",
                    "Ocena automatyczna niedostępna (błąd integracji z Claude API) - wymagana decyzja człowieka.",
                    trace);
        }
    }

    private MessageCreateParams buildParams(List<MessageParam> conversation) {
        MessageCreateParams.Builder builder = MessageCreateParams.builder()
                .model(properties.getModel())
                .maxTokens(properties.getMaxTokens())
                .system(SYSTEM_PROMPT)
                .thinking(ThinkingConfigAdaptive.builder().build())
                .outputConfig(OutputConfig.builder().effort(effort(properties.getEffort())).build())
                .messages(conversation);

        tools.values().forEach(tool -> builder.addTool(tool.definition()));
        builder.addTool(submitDecisionTool());
        return builder.build();
    }

    private ContentBlockParam runTool(ToolUseBlock call, List<String> trace) {
        AgentTool tool = tools.get(call.name());
        Map<?, ?> input = readInput(call);

        String result;
        boolean isError = false;
        if (tool == null) {
            result = "BŁĄD: nieznane narzędzie '" + call.name() + "'.";
            isError = true;
        } else {
            try {
                result = tool.execute(input);
            } catch (RuntimeException e) {
                log.warn("Narzędzie {} zakończyło się błędem", call.name(), e);
                result = "BŁĄD wykonania narzędzia: " + e.getMessage();
                isError = true;
            }
        }

        trace.add("TOOL %s%s -> %s".formatted(call.name(), input, collapse(result)));

        return ContentBlockParam.ofToolResult(ToolResultBlockParam.builder()
                .toolUseId(call.id())
                .content(result)
                .isError(isError)
                .build());
    }

    private ReasonAssessment readDecision(ToolUseBlock call, List<String> trace) {
        Map<?, ?> input = readInput(call);

        AgentDecision decision = parseDecision(AgentTool.stringArg(input, "decision"));
        String category = orDefault(AgentTool.stringArg(input, "category"), "OTHER");
        String justification = orDefault(AgentTool.stringArg(input, "justification"),
                "Agent nie podał uzasadnienia.");
        double confidence = parseConfidence(input.get("confidence"));

        trace.add("DECISION: %s | kategoria: %s | pewność: %.2f | %s"
                .formatted(decision, category, confidence, collapse(justification)));

        return new ReasonAssessment(decision, category, justification, confidence, List.copyOf(trace));
    }

    private static Map<?, ?> readInput(ToolUseBlock call) {
        try {
            Map<?, ?> input = call._input().convert(Map.class);
            return input == null ? Map.of() : input;
        } catch (RuntimeException e) {
            log.warn("Nie udało się odczytać argumentów narzędzia {}", call.name(), e);
            return Map.of();
        }
    }

    private static AgentDecision parseDecision(String raw) {
        if (raw == null) {
            return AgentDecision.ESCALATE_TO_HUMAN;
        }
        try {
            return AgentDecision.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            // Nieznana decyzja traktowana zachowawczo - do człowieka.
            return AgentDecision.ESCALATE_TO_HUMAN;
        }
    }

    private static double parseConfidence(Object raw) {
        if (raw instanceof Number number) {
            return Math.clamp(number.doubleValue(), 0.0, 1.0);
        }
        if (raw != null) {
            try {
                return Math.clamp(Double.parseDouble(String.valueOf(raw)), 0.0, 1.0);
            } catch (NumberFormatException ignored) {
                // brak sensownej wartości - zwracamy 0
            }
        }
        return 0.0;
    }

    private static Tool submitDecisionTool() {
        return Tool.builder()
                .name(SUBMIT_DECISION)
                .description("""
                        Zapisuje ostateczną decyzję w sprawie reklamacji i kończy ocenę.
                        Wywołaj dokładnie raz, po zebraniu potrzebnych faktów.""")
                .inputSchema(AgentTool.objectSchema(
                        Map.of(
                                "decision", Map.of(
                                        "type", "string",
                                        "enum", List.of("APPROVE", "ESCALATE_TO_HUMAN"),
                                        "description", "APPROVE gdy powód jest zasadny, "
                                                + "ESCALATE_TO_HUMAN gdy sprawa wymaga człowieka"),
                                "category", Map.of(
                                        "type", "string",
                                        "enum", List.of("PRODUCT_DEFECT", "SHIPPING_DAMAGE", "WRONG_ITEM",
                                                "BUYERS_REMORSE", "INSUFFICIENT_REASON", "SUSPECTED_ABUSE",
                                                "DATA_MISMATCH", "HIGH_VALUE", "OTHER"),
                                        "description", "Kategoria powodu reklamacji"),
                                "justification", Map.of(
                                        "type", "string",
                                        "description", "Zwięzłe uzasadnienie decyzji po polsku, "
                                                + "odwołujące się do zebranych faktów"),
                                "confidence", Map.of(
                                        "type", "number",
                                        "description", "Pewność decyzji w zakresie 0.0 - 1.0")),
                        List.of("decision", "category", "justification", "confidence")))
                .build();
    }

    private static OutputConfig.Effort effort(String value) {
        return switch (value == null ? "medium" : value.trim().toLowerCase()) {
            case "low" -> OutputConfig.Effort.LOW;
            case "high" -> OutputConfig.Effort.HIGH;
            case "xhigh" -> OutputConfig.Effort.XHIGH;
            case "max" -> OutputConfig.Effort.MAX;
            default -> OutputConfig.Effort.MEDIUM;
        };
    }

    private static String renderCase(ComplaintCase c) {
        return """
                Rozpatrz poniższą reklamację.

                numer_zamowienia: %s
                kwota_reklamacji_pln: %s
                data_zakupu_podana_przez_klienta: %s (dni temu: %d)
                powod_podany_przez_klienta: "%s"

                Zbierz fakty narzędziami, a następnie wywołaj submit_decision."""
                .formatted(c.orderNumber(),
                        c.amount().toPlainString(),
                        c.purchaseDate(),
                        c.daysSincePurchase(),
                        c.reason());
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    /** Skraca i spłaszcza tekst, żeby ślad agenta pozostał czytelny. */
    private static String collapse(String value) {
        String flat = value.replaceAll("\\s+", " ").trim();
        return flat.length() <= TRACE_VALUE_LIMIT ? flat : flat.substring(0, TRACE_VALUE_LIMIT) + "...";
    }
}
