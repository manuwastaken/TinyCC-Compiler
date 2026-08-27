package tinycc.implementation.expression;

import tinycc.parser.Token;
import tinycc.implementation.type.Type;
import tinycc.diagnostic.Locatable;

public class UnaryExp extends Expression {
    private final String operator;
    private final Expression operand;
    private final Type typeOperand;
    private final Token token;

    public UnaryExp(String operator, Expression operand, Token token) {
        this.operator = operator;
        this.operand = operand;
        this.typeOperand = null;
        this.token = token;
    }

    public UnaryExp(String operator, Type typeOperand, Token token) {
        this.operator = operator;
        this.operand = null;
        this.typeOperand = typeOperand;
        this.token = token;
    }

    public String getOperator() {
        return operator;
    }

    public Expression getOperand() {
        return operand;
    }

    public Type getTypeOperand() {
        return typeOperand;
    }

    @Override
    public Locatable getLocatable() {
        return token;
    }

    @Override
    public boolean isLValue() {
        if (operator.equals("*")) {
            return getType() != null && getType().isComplete();
        }
        return false;
    }

    @Override
    public String toString() {
        if (operator.equals("sizeof") && typeOperand != null) {
            return "Unary_sizeof[" + typeOperand.toString() + "]";
        }
        return "Unary_" + operator + "[" + (operand != null ? operand.toString() : typeOperand.toString()) + "]";
    }
}