package com.ResolveX.ResolveX.service;

import com.ResolveX.ResolveX.entity.Incident;
import com.ResolveX.ResolveX.entity.IncidentActivity;
import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.repository.IncidentActivityRepository;
import org.springframework.stereotype.Service;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Service
public class IncidentActivityService {

    public static final String TYPE_INCIDENT_CREATED = "INCIDENT_CREATED";
    public static final String TYPE_INCIDENT_UPDATED = "INCIDENT_UPDATED";
    public static final String TYPE_INCIDENT_ASSIGNED = "INCIDENT_ASSIGNED";
    public static final String TYPE_INCIDENT_STATUS_CHANGED = "INCIDENT_STATUS_CHANGED";
    public static final String TYPE_COMMENT_ADDED = "COMMENT_ADDED";
    public static final String TYPE_INTERNAL_COMMENT_ADDED = "INTERNAL_COMMENT_ADDED";

    private final IncidentActivityRepository activityRepository;

    public IncidentActivityService(IncidentActivityRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    public IncidentActivity record(
            Incident incident,
            User actor,
            String activityType,
            String message,
            Map<String, Object> metadata
    ) {
        String truncatedMessage = truncate(message, 500);
        String json = toJson(metadata);
        return activityRepository.save(
                new IncidentActivity(incident, actor, activityType, truncatedMessage, json)
        );
    }

    public List<IncidentActivity> getTimeline(Long incidentId, boolean includeInternalNotes) {
        if (includeInternalNotes) {
            return activityRepository.findByIncident_IdOrderByCreatedAtDescIdDesc(incidentId);
        }
        return activityRepository.findByIncident_IdAndActivityTypeNotOrderByCreatedAtDescIdDesc(
                incidentId,
                TYPE_INTERNAL_COMMENT_ADDED
        );
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String toJson(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder("{");
        Iterator<Map.Entry<String, Object>> iterator = metadata.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Object> entry = iterator.next();
            builder.append('"').append(escapeJson(entry.getKey())).append("\":");
            Object value = entry.getValue();
            if (value == null) {
                builder.append("null");
            } else if (value instanceof Number || value instanceof Boolean) {
                builder.append(value);
            } else {
                builder.append('"').append(escapeJson(value.toString())).append('"');
            }
            if (iterator.hasNext()) {
                builder.append(',');
            }
        }
        builder.append('}');
        return builder.toString();
    }

    private String escapeJson(String input) {
        StringBuilder escaped = new StringBuilder(input.length() + 8);
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            switch (ch) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) ch));
                    } else {
                        escaped.append(ch);
                    }
                }
            }
        }
        return escaped.toString();
    }
}
