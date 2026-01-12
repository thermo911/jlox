package com.github.thermo911;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static com.github.thermo911.TokenType.*;
import static java.util.Arrays.asList;

/*
expression     → assignment ;
assignment     → IDENTIFIER "=" assignment
               | logic_or ;
logic_or       → logic_and ( "or" logic_and )* ;
logic_and      → equality ( "and" equality )* ;
equality       → comparison ( ( "!=" | "==" ) comparison )* ;
comparison     → term ( ( ">" | ">=" | "<" | "<=" ) term )* ;
term           → factor ( ( "-" | "+" ) factor )* ;
factor         → unary ( ( "/" | "*" ) unary )* ;
unary          → ( "!" | "-" ) unary | call ;
call           → primary ( "(" arguments? ")" )* ;
primary        → "true" | "false" | "nil" | NUMBER | STRING
               | "(" expression ")"
               | IDENTIFIER ;
arguments      → expression ( "," expression )* ;
*/

/*
program        → declaration* EOF ;
declaration    → varDecl | statement ;
statement      → exprStmt | ifStmt | printStmt | whileStmt | forStmt | blockStmt;
forStmt        → "for" "(" ( varDecl | exprStmt | ";" )
                 expression? ";"
                 expression? ")" statement ;
exprStmt       → expression ";" ;
ifStmt         → "if" "(" expression ")" statement ( "else" statement )? ;
whileStmt      → "while" "(" expression ")" statement ;
printStmt      → "print" expression ";" ;
blockStmt      → "{" declaration* "}" ;
*/

public class Parser {

    private final List<Token> tokens;
    private int curr;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }


    public List<Stmt> parse() {
        List<Stmt> statements = new ArrayList<>();
        while (!isDone()) {
            statements.add(declaration());
        }
        return statements;
    }

    private Stmt declaration() {
        if (matchAny(VAR)) {
            return varDeclaration();
        }
        return statement();
    }

    private Stmt.Var varDeclaration() {
        Token name = consume(IDENTIFIER, "Expect variable name.");
        Expr initializer = null;
        if (matchAny(EQUAL)) {
            initializer = expression();
        }
        consume(SEMICOLON, "Expect ';' after variable declaration.");
        return new Stmt.Var(name, initializer);
    }

    private Stmt statement() {
        if (matchAny(IF)) {
            return ifStatement();
        }
        if (matchAny(WHILE)) {
            return whileStatement();
        }
        if (matchAny(FOR)) {
            return forStatement();
        }
        if (matchAny(PRINT)) {
            return printStatement();
        }
        if (matchAny(LEFT_BRACE)) {
            return blockStatement();
        }
        return expressionStatement();
    }

    private Stmt.If ifStatement() {
        // It is unnecessary to require '(' before condition to successfully parse IF-statement.
        // Expect it anyway to make syntax more clear.
        consume(LEFT_PAREN, "Expect '(' before condition.");
        Expr condition = expression();
        consume(RIGHT_PAREN, "Expect ')' after condition.");
        Stmt thenBranch = statement();
        Stmt elseBranch = null;
        if (matchAny(ELSE)) {
            // Warning: "dangling else" problem here.
            // Each "else" block is associated with the nearest "if".
            elseBranch = statement();
        }
        return new Stmt.If(condition, thenBranch, elseBranch);
    }

    private Stmt.While whileStatement() {
        consume(LEFT_PAREN, "Expect '(' before condition.");
        Expr condition = expression();
        consume(RIGHT_PAREN, "Expect ')' after condition.");
        Stmt body = statement();
        return new Stmt.While(condition, body);
    }

    private Stmt forStatement() {
        consume(LEFT_PAREN, "Expect '(' after 'for'.");
        Stmt initializer;
        if (matchAny(SEMICOLON)) {
            initializer = null;
        } else if (matchAny(VAR)) {
            initializer = varDeclaration();
        } else {
            initializer = expressionStatement();
        }
        Expr condition = null;
        if (peek().type() != SEMICOLON) {
            condition = expression();
        }
        consume(SEMICOLON, "Expect ';' after loop condition.");
        Expr increment = null;
        if (peek().type() != RIGHT_PAREN) {
            increment = expression();
        }
        consume(RIGHT_PAREN, "Expect ')' after 'for' clauses.");
        Stmt body = statement();
        return desugarFor(initializer, condition, increment, body);
    }

    private Stmt desugarFor(Stmt initializer, Expr condition, Expr increment, Stmt body) {
        if (condition == null) {
            condition = new Expr.Literal(true);
        }
        if (increment != null) {
            body = new Stmt.Block(asList(body, new Stmt.Expression(increment)));
        }
        Stmt stmt = new Stmt.While(condition, body);
        if (initializer != null) {
            stmt = new Stmt.Block(asList(initializer, stmt));
        }
        return stmt;
    }

    private Stmt.Print printStatement() {
        Expr expr = expression();
        consume(SEMICOLON, "Expect ';' at the end of print statement.");
        return new Stmt.Print(expr);
    }

    private Stmt.Block blockStatement() {
        List<Stmt> statements = new ArrayList<>();
        while (peek().type() != RIGHT_BRACE && !isDone()) {
            statements.add(declaration());
        }
        consume(RIGHT_BRACE, "Expect '}' at the end of block statement.");
        return new Stmt.Block(statements);
    }

    private Stmt.Expression expressionStatement() {
        Expr expr = expression();
        consume(SEMICOLON, "Expect ';' at the end of expression statement.");
        return new Stmt.Expression(expr);
    }

    private Expr expression() {
        return assignment();
    }

    private Expr assignment() {
        Expr expr = or();
        if (matchAny(EQUAL)) {
            Token equals = prev();
            Expr value = assignment();
            if (expr instanceof Expr.Variable variable) {
                return new Expr.Assign(variable.name, value);
            }
            throw new ParseError(equals, "Invalid assignment target.");
        }
        return expr;
    }

    private Expr or() {
        return leftAssociativeLogical(this::and, OR);
    }

    private Expr and() {
        return leftAssociativeLogical(this::equality, AND);
    }

    private Expr leftAssociativeLogical(Supplier<Expr> nextPrecedence, TokenType operatorType) {
        Expr expr = nextPrecedence.get();
        while (matchAny(operatorType)) {
            Token operator = prev();
            Expr right = nextPrecedence.get();
            expr = new Expr.Logical(expr, operator, right);
        }
        return expr;
    }

    private Expr equality() {
        return leftAssociativeBinary(this::comparison, EQUAL_EQUAL, BANG_EQUAL);
    }

    private Expr comparison() {
        return leftAssociativeBinary(this::term, GREATER, GREATER_EQUAL, LESS, LESS_EQUAL);
    }

    private Expr term() {
        return leftAssociativeBinary(this::factor, PLUS, MINUS);
    }

    private Expr factor() {
        return leftAssociativeBinary(this::unary, SLASH, STAR);
    }

    private Expr leftAssociativeBinary(Supplier<Expr> nextPrecedence, TokenType... operatorTypes) {
        Expr expr = nextPrecedence.get();
        while (matchAny(operatorTypes)) {
            Token operator = prev();
            Expr right = nextPrecedence.get();
            expr = new Expr.Binary(expr, operator, right);
        }
        return expr;
    }

    private Expr unary() {
        if (matchAny(BANG, MINUS)) {
            Token operator = prev();
            return new Expr.Unary(operator, unary());
        }
        return call();
    }

    private Expr call() {
        Expr expr = primary();
        while (true) {
            if (matchAny(LEFT_PAREN)) {
                expr = finishCall(expr);
            } else {
                break;
            }
        }
        return expr;
    }

    private Expr finishCall(Expr callee) {
        List<Expr> arguments = new ArrayList<>();
        if (peek().type() != RIGHT_PAREN) {
            do {
                if (arguments.size() > 255) {
                    // TODO: the parser is in valid state. Report error but do not throw it.
                    throw new ParseError(peek(), "Can't have more than 255 arguments.");
                }
                arguments.add(expression());
            } while (matchAny(COMMA));
        }
        Token paren = consume(RIGHT_PAREN, "Expect ')' after arguments.");
        return new Expr.Call(callee, paren, arguments);
    }

    private Expr primary() {
        if (matchAny(FALSE)) {
            return new Expr.Literal(false);
        }
        if (matchAny(TRUE)) {
            return new Expr.Literal(true);
        }
        if (matchAny(NIL)) {
            return new Expr.Literal(null);
        }
        if (matchAny(NUMBER, STRING)) {
            return new Expr.Literal(prev().literal());
        }
        if (matchAny(LEFT_PAREN)) {
            Expr expr = expression();
            consume(RIGHT_PAREN, "Expect ')' after expression.");
            return new Expr.Grouping(expr);
        }
        if (matchAny(IDENTIFIER)) {
            return new Expr.Variable(prev());
        }
        throw new ParseError(peek(), "Expect expression");
    }

    private Token consume(TokenType type, String errorMsg) {
        Token token = nextToken();
        if (token == null || token.type() != type) {
            throw new ParseError(token, errorMsg);
        }
        return token;
    }

    private boolean matchAny(TokenType... types) {
        Token token = peek();
        if (token == null) {
            return false;
        }
        for (TokenType type : types) {
            if (token.type() == type) {
                nextToken();
                return true;
            }
        }
        return false;
    }

    private Token nextToken() {
        if (isDone()) {
            return null;
        }
        curr++;
        return prev();
    }

    private Token prev() {
        return curr == 0 ? null : tokens.get(curr - 1);
    }

    private Token peek() {
        return tokens.get(curr);
    }

    private boolean isDone() {
        return peek().type() == EOF;
    }
}
