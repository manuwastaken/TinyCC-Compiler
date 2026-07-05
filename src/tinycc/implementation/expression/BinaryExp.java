package tinycc.implementation.expression;

public class BinaryExp extends Expression {
    private final String operator; 
    private final Expression left;
    private final Expression right;

    public BinaryExp(String operator, Expression left, Expression right) {
        if (operator == null || left == null || right == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.operator = operator;
        this.left = left;
        this.right = right;
    }

    @Override
    public String toString() {
        return "Binary_" + operator + "[" + left.toString() + ", " + right.toString() + "]";
    }
}
