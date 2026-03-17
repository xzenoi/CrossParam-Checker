package model;

public record InjectionPosition(
    String prefix,
    String replaced,
    String suffix
) {}
