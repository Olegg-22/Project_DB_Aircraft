package com.aircraft.production.model;

import java.util.Arrays;
import java.util.List;

public record TableConfig(
        String tableName,
        String title,
        String help,
        List<Role> roles,
        List<ColumnConfig> columns,
        String orderBy
) {
    public TableConfig(String tableName, String title, String help, Role[] roles, List<ColumnConfig> columns, String orderBy) {
        this(tableName, title, help, Arrays.asList(roles), columns, orderBy);
    }

    public List<ColumnConfig> primaryKeys() {
        return columns.stream().filter(ColumnConfig::isPrimaryKey).toList();
    }

    public boolean availableFor(Role role) {
        return roles.contains(role);
    }

    @Override
    public String toString() {
        return title;
    }
}
