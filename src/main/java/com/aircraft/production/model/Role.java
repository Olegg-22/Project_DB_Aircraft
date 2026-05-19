package com.aircraft.production.model;

public enum Role {
    EMPLOYER("Работодатель"),
    TESTER("Тестировщик"),
    MASTER("Мастер");

    private final String title;

    Role(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    @Override
    public String toString() {
        return title;
    }
}
