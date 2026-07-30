package com.example.complaints.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.example.complaints.agent.ClaudeComplaintAgent;
import com.example.complaints.agent.HeuristicReasonEvaluator;
import com.example.complaints.agent.ReasonEvaluator;
import com.example.complaints.agent.tool.AgentTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Wybór implementacji oceniającej powód reklamacji.
 *
 * <p>Tryb {@code auto} pozwala uruchomić aplikację i testy bez klucza API - wtedy używana
 * jest lokalna heurystyka. Z kluczem (zmienna ANTHROPIC_API_KEY) włącza się agent Claude.
 */
@Configuration
public class AgentConfiguration {

    private static final Logger log = LoggerFactory.getLogger(AgentConfiguration.class);

    @Bean
    public ReasonEvaluator reasonEvaluator(AgentProperties properties, List<AgentTool> tools) {
        AgentProperties.Mode mode = properties.getMode();

        if (mode == AgentProperties.Mode.HEURISTIC) {
            log.info("Ocena powodu reklamacji: tryb HEURISTIC (bez Claude API)");
            return new HeuristicReasonEvaluator();
        }

        String apiKey = resolveApiKey(properties);
        if (mode == AgentProperties.Mode.AUTO && apiKey == null) {
            log.warn("Brak klucza ANTHROPIC_API_KEY - używam ewaluatora heurystycznego. "
                    + "Ustaw zmienną środowiskową, aby włączyć agenta Claude.");
            return new HeuristicReasonEvaluator();
        }

        AnthropicClient client = apiKey == null
                ? AnthropicOkHttpClient.fromEnv()
                : AnthropicOkHttpClient.builder().apiKey(apiKey).build();

        log.info("Ocena powodu reklamacji: agent Claude, model {}, narzędzia: {}",
                properties.getModel(), tools.stream().map(AgentTool::name).toList());
        return new ClaudeComplaintAgent(client, properties, tools);
    }

    private static String resolveApiKey(AgentProperties properties) {
        if (properties.getApiKey() != null && !properties.getApiKey().isBlank()) {
            return properties.getApiKey();
        }
        String fromEnv = System.getenv("ANTHROPIC_API_KEY");
        return fromEnv == null || fromEnv.isBlank() ? null : fromEnv;
    }
}
