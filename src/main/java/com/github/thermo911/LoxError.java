package com.github.thermo911;

public record LoxError(int line, String where, String message) {
    @Override
    public String toString() {
        String s = "Line " + line + ": ";
        if (where != null && !where.isEmpty()) {
            s += "near '" + where + "': ";
        }
        return s + message;
    }
}
