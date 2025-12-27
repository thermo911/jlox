package com.github.thermo911;

public record Token(TokenType type, int line, String lexeme, Object literal) {
}
