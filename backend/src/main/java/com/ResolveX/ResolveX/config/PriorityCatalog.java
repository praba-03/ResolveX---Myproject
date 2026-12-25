package com.ResolveX.ResolveX.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PriorityCatalog {

    public static final Set<String> VALID_PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    public static final List<Map<String, Object>> PRIORITIES = List.of(
            Map.of("code", "LOW", "name", "Low", "rank", 1),
            Map.of("code", "MEDIUM", "name", "Medium", "rank", 2),
            Map.of("code", "HIGH", "name", "High", "rank", 3),
            Map.of("code", "CRITICAL", "name", "Critical", "rank", 4)
    );

    private PriorityCatalog() {
    }

    public static boolean isValid(String priority) {
        return priority != null && VALID_PRIORITIES.contains(priority);
    }
}
