package com.backend.innfrapulseapi.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ported from monolith util/JsonUtil.
 *
 * The monolith implementation was built on org.json (JSONObject / JSONArray) which is not
 * available on the identity-service classpath, so the parsing was rewritten on top of
 * Jackson (com.fasterxml.jackson.databind). The public helper names are kept identical so
 * that the ported callers keep working.
 */
@Component
public class JsonUtil {

    /**
     * The monolith stored a JSON null as the literal string "org.json.JSONObject$Null".
     * The sentinel is kept so that payloads produced by the monolith are still understood.
     */
    private static final String JSON_NULL_SENTINEL = "org.json.JSONObject$Null";

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, Object> toMap(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node == null || node.isNull()) {
                return null;
            }
            return toMap(node);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid JSON payload", e);
        }
    }

    public Map<String, Object> toMap(JsonNode jsonNode) {
        if (jsonNode == null || jsonNode.isNull()) {
            return null;
        }

        Map<String, Object> map = new LinkedHashMap<>();
        Iterator<String> keys = jsonNode.fieldNames();
        while (keys.hasNext()) {
            String key = keys.next();
            map.put(key, toJavaValue(jsonNode.get(key)));
        }
        return map;
    }

    public List<Object> toList(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node == null || node.isNull()) {
                return null;
            }
            return toList(node);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid JSON payload", e);
        }
    }

    public List<Object> toList(JsonNode arrayNode) {
        if (arrayNode == null || arrayNode.isNull()) {
            return null;
        }

        List<Object> list = new ArrayList<>();
        for (JsonNode element : arrayNode) {
            list.add(toJavaValue(element));
        }
        return list;
    }

    /**
     * Replaces the JSON null representations with a real java null.
     */
    public void replaceJsonNullWithJavaNull(Map<String, Object> map) {
        if (map == null) {
            return;
        }

        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Map) {
                replaceJsonNullWithJavaNull(castMap(value));
            } else if (value instanceof List) {
                replaceJsonNullWithJavaNull(castList(value));
            } else if (value == null || JSON_NULL_SENTINEL.equals(value)) {
                entry.setValue(null);
            }
        }
    }

    public void replaceJsonNullWithJavaNull(List<Object> list) {
        if (list == null) {
            return;
        }

        for (int i = 0; i < list.size(); i++) {
            Object value = list.get(i);
            if (value instanceof Map) {
                replaceJsonNullWithJavaNull(castMap(value));
            } else if (value instanceof List) {
                replaceJsonNullWithJavaNull(castList(value));
            } else if (value == null || JSON_NULL_SENTINEL.equals(value)) {
                list.set(i, null);
            }
        }
    }

    /**
     * Replaces the "org.json.JSONObject$Null" sentinel with a real JSON null.
     */
    public JsonNode replaceNullValues(JsonNode node) {
        if (node == null) {
            return null;
        }

        if (node.isObject()) {
            com.fasterxml.jackson.databind.node.ObjectNode result = objectMapper.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                result.set(field.getKey(), replaceNullValues(field.getValue()));
            }
            return result;
        }

        if (node.isArray()) {
            com.fasterxml.jackson.databind.node.ArrayNode result = objectMapper.createArrayNode();
            for (JsonNode element : node) {
                result.add(replaceNullValues(element));
            }
            return result;
        }

        if (node.isTextual() && JSON_NULL_SENTINEL.equals(node.asText())) {
            return objectMapper.nullNode();
        }

        return node;
    }

    private Object toJavaValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isObject()) {
            return toMap(node);
        }
        if (node.isArray()) {
            return toList(node);
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        if (node.isNumber()) {
            return node.numberValue();
        }
        return node.asText();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Object value) {
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private List<Object> castList(Object value) {
        return (List<Object>) value;
    }
}
