package com.sportclub.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReportRow implements Exportable {
    private final Map<String, String> values = new LinkedHashMap<>();

    public ReportRow addValue(String column, String value) {
        values.put(column, value);
        return this;
    }

    public String getValue(String column) {
        return values.getOrDefault(column, "");
    }

    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(values);
    }

    @Override
    public String toCsvRow() {
        return values.values()
                .stream()
                .map(v -> "\"" + (v == null ? "" : v.replace("\"", "\"\"")) + "\"")
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }
}
