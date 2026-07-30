package com.example.complaints.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Konfiguracja agenta oceniającego powód reklamacji.
 */
@ConfigurationProperties(prefix = "complaints.agent")
public class AgentProperties {

    public enum Mode {
        /** Claude, jeśli dostępny jest klucz API; w przeciwnym razie ewaluator heurystyczny. */
        AUTO,
        /** Zawsze Claude API (błąd konfiguracji, jeśli brak poświadczeń). */
        CLAUDE,
        /** Zawsze lokalna heurystyka - tryb offline/demo bez kosztów. */
        HEURISTIC
    }

    private Mode mode = Mode.AUTO;

    /** Identyfikator modelu Claude. */
    private String model = "claude-opus-5";

    /** Poziom wysiłku modelu: low | medium | high | xhigh | max. */
    private String effort = "medium";

    /** Limit tokenów odpowiedzi (obejmuje myślenie modelu). */
    private long maxTokens = 8000;

    /** Maksymalna liczba obrotów pętli agentowej (zabezpieczenie przed zapętleniem). */
    private int maxIterations = 8;

    /** Opcjonalny klucz API; domyślnie brany ze zmiennej środowiskowej ANTHROPIC_API_KEY. */
    private String apiKey;

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getEffort() {
        return effort;
    }

    public void setEffort(String effort) {
        this.effort = effort;
    }

    public long getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(long maxTokens) {
        this.maxTokens = maxTokens;
    }

    public int getMaxIterations() {
        return maxIterations;
    }

    public void setMaxIterations(int maxIterations) {
        this.maxIterations = maxIterations;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
}
