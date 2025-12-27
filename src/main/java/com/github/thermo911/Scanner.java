package com.github.thermo911;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.github.thermo911.TokenType.*;

public class Scanner {

    private static final Map<String, TokenType> KEYWORDS;
    static {
        KEYWORDS = new HashMap<>();
        KEYWORDS.put("and", AND);
        KEYWORDS.put("class", CLASS);
        KEYWORDS.put("else", ELSE);
        KEYWORDS.put("false", FALSE);
        KEYWORDS.put("for", FOR);
        KEYWORDS.put("fun", FUN);
        KEYWORDS.put("if", IF);
        KEYWORDS.put("nil", NIL);
        KEYWORDS.put("or", OR);
        KEYWORDS.put("print", PRINT);
        KEYWORDS.put("return", RETURN);
        KEYWORDS.put("super", SUPER);
        KEYWORDS.put("this", THIS);
        KEYWORDS.put("true", TRUE);
        KEYWORDS.put("var", VAR);
        KEYWORDS.put("while", WHILE);
    }

    private final String source;

    private int start;
    private int current;
    private int line = 1;
    private List<Token> tokens = new ArrayList<>();

    public Scanner(String source) {
        this.source = source;
    }

    public List<Token> scanTokens() {
        while (!isDone()) {
            start = current;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, line, "", null));
        return tokens;
    }

    private boolean isDone() {
        return current >= source.length();
    }

    private void scanToken() {
        char c = nextChar();
        switch (c) {
            case '(' -> addToken(LEFT_PAREN);
            case ')' -> addToken(RIGHT_PAREN);
            case '{' -> addToken(LEFT_BRACE);
            case '}' -> addToken(RIGHT_BRACE);
            case ',' -> addToken(COMMA);
            case '.' -> addToken(DOT);
            case '-' -> addToken(MINUS);
            case '+' -> addToken(PLUS);
            case ';' -> addToken(SEMICOLON);
            case '*' -> addToken(STAR);
            case '!' -> addToken(matchNext('=') ? BANG_EQUAL : BANG);
            case '=' -> addToken(matchNext('=') ? EQUAL_EQUAL : EQUAL);
            case '<' -> addToken(matchNext('=') ? LESS_EQUAL : LESS);
            case '>' -> addToken(matchNext('=') ? GREATER_EQUAL : GREATER);
            case '/' -> {
                if (matchNext('/')) {
                    while (peek() != '\n' && !isDone()) nextChar();
                } else {
                    addToken(SLASH);
                }
            }
            case '\n' -> line++;
            case '"' -> string();
            default -> {
                if (isDigit(c)) {
                    number();
                } else if (isAlpha(c)) {
                    identifier();
                } else if (isWhitespace(c)) {
                    // Ignore.
                } else {
                    throw new IllegalArgumentException("Unexpected character.");
                }
            }
        }
    }

    private char nextChar() {
        return source.charAt(current++);
    }

    private boolean matchNext(char expected) {
        if (peek() != expected) {
            return false;
        }
        current++;
        return true;
    }

    private char peek() {
        if (isDone()) {
            return '\0';
        }
        return source.charAt(current);
    }

    private char peekNext() {
        if (current + 1 >= source.length()) {
            return '\0';
        }
        return source.charAt(current + 1);
    }

    private void string() {
        while (peek() != '"' && !isDone()) {
            nextChar();
        }
        if (isDone()) {
            throw new IllegalArgumentException(/* TODO */);
        }
        nextChar();
        addToken(STRING, source.substring(start + 1, current - 1));
    }

    private boolean isAlphaNumeric(char c) {
        return isAlpha(c) || isDigit(c);
    }

    private boolean isDigit(char c) {
        return '0' <= c && c <= '9';
    }

    private boolean isAlpha(char c) {
        return 'a' <= c && c <= 'z' || 'A' <= c && c <= 'Z' || c == '_';
    }

    private boolean isWhitespace(char c) {
        return c == ' ' || c == '\r' || c == '\t';
    }

    private void number() {
        while (isDigit(peek())) {
            nextChar();
        }

        // Look for a fractional part.
        if (peek() == '.' && isDigit(peekNext())) {
            // Consume the "."
            nextChar();
            while (isDigit(peek())) {
                nextChar();
            }
        }

        addToken(NUMBER, Double.parseDouble(source.substring(start, current)));
    }

    private void identifier() {
        while (isAlphaNumeric(peek())) {
            nextChar();
        }
        String lexeme = lexeme();
        TokenType tokenType = KEYWORDS.get(lexeme);
        if (tokenType == null) {
            addToken(IDENTIFIER);
        } else {
            addToken(tokenType);
        }
    }

    private void addToken(TokenType type) {
        addToken(type, null);
    }

    private void addToken(TokenType type, Object literal) {
        tokens.add(new Token(type, line, lexeme(), literal));
    }

    private String lexeme() {
        return source.substring(start, current);
    }
}
