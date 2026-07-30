package com.example.complaints.agent.tool;

import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Tool;

import java.util.List;
import java.util.Map;

/**
 * Narzędzie, które agent może wywołać w trakcie oceny reklamacji.
 * Wykonuje się po stronie aplikacji (client-side tool use).
 */
public interface AgentTool {

    String name();

    /** Definicja narzędzia wysyłana do modelu. */
    Tool definition();

    /**
     * Wykonuje narzędzie.
     *
     * @param input argumenty wywołania (surowe, sparsowane z JSON-a)
     * @return wynik w formie tekstowej, wracający do modelu jako tool_result
     */
    String execute(Map<?, ?> input);

    /** Pomocnik do budowy prostego schematu wejścia. */
    static Tool.InputSchema objectSchema(Map<String, Map<String, Object>> properties, List<String> required) {
        Tool.InputSchema.Properties.Builder props = Tool.InputSchema.Properties.builder();
        properties.forEach((key, spec) -> props.putAdditionalProperty(key, JsonValue.from(spec)));
        return Tool.InputSchema.builder()
                .properties(props.build())
                .required(required)
                .build();
    }

    /** Bezpieczne odczytanie argumentu tekstowego. */
    static String stringArg(Map<?, ?> input, String key) {
        Object value = input == null ? null : input.get(key);
        return value == null ? null : String.valueOf(value);
    }
}
