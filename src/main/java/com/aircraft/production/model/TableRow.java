package com.aircraft.production.model;

import java.util.Map;

public record TableRow(Map<String, Object> rawValues, Map<String, Object> displayValues) {
}
