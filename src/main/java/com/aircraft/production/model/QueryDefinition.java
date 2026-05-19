package com.aircraft.production.model;

import java.util.Arrays;
import java.util.List;

public record QueryDefinition(
        String id,
        String title,
        String description,
        List<Role> roles,
        String sql,
        List<ParameterConfig> parameters
) {
    public QueryDefinition(String id, String title, String description, Role[] roles, String sql, List<ParameterConfig> parameters) {
        this(id, title, description, Arrays.asList(roles), sql, parameters);
    }

    public boolean availableFor(Role role) {
        return roles.contains(role);
    }

    @Override
    public String toString() {
        return id + ". " + title;
    }
}
