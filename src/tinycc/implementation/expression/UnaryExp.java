package tinycc.implementation.expression;

import tinycc.implementation.type.Type;

public class UnaryExp extends Expression {
    private final String operator; 
    private final Expression exprOperand;
    private final Type typeOperand;

    // Constructor for expressions: *, &, !, sizeof(expr)
    public UnaryExp(String operator, Expression operand) {
        if (operator == null || operand == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.operator = operator;
        this.exprOperand = operand;
        this.typeOperand = null;
    }

    // Constructor for sizeof(type)
    public UnaryExp(String operator, Type typeOperand) {
        if (operator == null || typeOperand == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.operator = operator;
        this.exprOperand = null;
        this.typeOperand = typeOperand;
    }

    @Override
    public String toString() {
        String operandStr = (exprOperand != null) ? exprOperand.toString() : typeOperand.toString();
        return "Unary_" + operator + "[" + operandStr + "]";
    }
}