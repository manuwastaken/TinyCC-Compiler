package tinycc.implementation.expression;

import tinycc.parser.Token;
import tinycc.diagnostic.Locatable;

public class BinaryExp extends Expression {
    private final String operator;
    private final Expression left;
    private final Expression right;
    private final Token token;

    public BinaryExp(String operator, Expression left, Expression right, Token token) {
        this.operator = operator;
        this.left = left;
        this.right = right;
        this.token = token;
    }

    public String getOperator() {
        return operator;
    }

    public Expression getLeft() {
        return left;
    }

    public Expression getRight() {
        return right;
    }

    @Override
    public Locatable getLocatable() {
        return token;
    }

    @Override
    public boolean isLValue() {
        return operator.equals("=");
    }

    @Override
    public String toString() {
        return "Binary_" + operator + "[" + left.toString() + ", " + right.toString() + "]";
    }
}