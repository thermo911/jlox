package com.github.thermo911;

public class AstPrinter implements Expr.Visitor<String> {
    @Override
    public String visitAssign(Expr.Assign a) {
        return parenthesize(a.name.lexeme() + "=", a.value);
    }

    @Override
    public String visitBinary(Expr.Binary b) {
        return parenthesize(b.operator.lexeme(), b.left, b.right);
    }

    @Override
    public String visitGrouping(Expr.Grouping g) {
        return parenthesize("group", g.expression);
    }

    @Override
    public String visitLiteral(Expr.Literal l) {
        return l.value == null ? "nil" : l.value.toString();
    }

    @Override
    public String visitLogical(Expr.Logical l) {
        return parenthesize(l.operator.lexeme(), l.left, l.right);
    }

    @Override
    public String visitUnary(Expr.Unary u) {
        return parenthesize(u.operator.lexeme(), u.right);
    }

    @Override
    public String visitVariable(Expr.Variable v) {
        return v.name.lexeme();
    }

    private String parenthesize(String name, Expr... exprs) {
        StringBuilder builder = new StringBuilder();
        builder.append("(").append(name);
        for (Expr expr : exprs) {
            builder.append(" ");
            builder.append(expr.accept(this));
        }
        builder.append(")");
        return builder.toString();
    }
}
