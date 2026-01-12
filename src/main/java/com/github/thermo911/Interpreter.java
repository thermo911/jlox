package com.github.thermo911;

import java.util.List;
import java.util.Objects;

public class Interpreter implements Expr.Visitor<Object>, Stmt.Visitor<Void> {

    private Environment env = new Environment();

    public void interpret(List<Stmt> statements) {
        for (Stmt stmt : statements) {
            execute(stmt);
        }
    }

    private void execute(Stmt stmt) {
        stmt.accept(this);
    }

    @Override
    public Void visitExpression(Stmt.Expression e) {
        evaluate(e.expression);
        return null;
    }

    @Override
    public Void visitIf(Stmt.If i) {
        if (isTruthy(evaluate(i.condition))) {
            execute(i.thenBranch);
        } else if (i.elseBranch != null) {
            execute(i.elseBranch);
        }
        return null;
    }

    @Override
    public Void visitPrint(Stmt.Print p) {
        Object result = evaluate(p.expression);
        System.out.println(result);
        return null;
    }

    @Override
    public Void visitVar(Stmt.Var v) {
        Object value = evaluate(v.initializer);
        env.define(v.name.lexeme(), value);
        return null;
    }

    @Override
    public Void visitWhile(Stmt.While w) {
        while (isTruthy(evaluate(w.condition))) {
            execute(w.body);
        }
        return null;
    }

    @Override
    public Void visitBlock(Stmt.Block b) {
        Environment previous = env;
        env = new Environment(previous);
        try {
            for (Stmt stmt : b.statements) {
                execute(stmt);
            }
        } finally {
            env = previous;
        }
        return null;
    }

    private Object evaluate(Expr expr) {
        return expr.accept(this);
    }

    @Override
    public Object visitAssign(Expr.Assign a) {
        Object value = evaluate(a.value);
        env.assign(a.name.lexeme(), value);
        return value;
    }

    @Override
    public Object visitBinary(Expr.Binary b) {
        Object left = b.left.accept(this);
        Object right = b.right.accept(this);
        return switch (b.operator.type()) {
            case MINUS -> (double) left - (double) right;
            case SLASH -> (double) left / (double) right;
            case STAR -> (double) left * (double) right;
            case EQUAL_EQUAL -> isEqual(left, right);
            case BANG_EQUAL -> !isEqual(left, right);
            case GREATER -> (double) left > (double) right;
            case GREATER_EQUAL -> (double) left >= (double) right;
            case LESS -> (double) left < (double) right;
            case LESS_EQUAL -> (double) left <= (double) right;
            case PLUS -> {
                if (left instanceof Double && right instanceof Double) {
                    yield (double) left + (double) right;
                }
                if (left instanceof String && right instanceof String) {
                    yield left + (String) right;
                }
                throw new EvaluateError("Operator '+' does not support the operands types");
            }
            default -> throw new EvaluateError("Unexpected binary operator: " + b.operator.lexeme());
        };
    }

    @Override
    public Object visitCall(Expr.Call c) {
        Object callee = evaluate(c.callee);
        List<Object> arguments = c.arguments.stream().map(this::evaluate).toList();
        if (!(callee instanceof LoxCallable loxCallable)) {
            // TODO: error handling
            throw new EvaluateError(expr.paren,
                    "Can only call functions and classes.");
        }
        LoxCallable function = (LoxCallable) callee;
        return loxCallable.call(this, arguments);
    }

    private boolean isEqual(Object left, Object right) {
        return Objects.equals(left, right);
    }

    @Override
    public Object visitGrouping(Expr.Grouping g) {
        return g.expression.accept(this);
    }

    @Override
    public Object visitLiteral(Expr.Literal l) {
        return l.value;
    }

    @Override
    public Object visitLogical(Expr.Logical l) {
        Object left = evaluate(l.left);
        if (l.operator.type() == TokenType.OR) {
            if (isTruthy(left)) {
                return left;
            }
        } else if (!isTruthy(left)) {
            return left;
        }
        return evaluate(l.right);
    }

    @Override
    public Object visitUnary(Expr.Unary u) {
        Object right = u.right.accept(this);
        return switch (u.operator.type()) {
            case MINUS -> -(double) right;
            case BANG -> !isTruthy(right);
            default -> throw new EvaluateError("Unexpected operator: " + u.operator.type());
        };
    }

    @Override
    public Object visitVariable(Expr.Variable v) {
        return env.get(v.name.lexeme());
    }

    private boolean isTruthy(Object u) {
        if (u instanceof Boolean b) {
            return b;
        }
        return u != null;
    }
}
