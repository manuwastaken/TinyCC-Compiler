package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;

public class ReturnStatement extends Statement {
    private final Expression expression; // Can be null if it's a plain "return;"

    public ReturnStatement(Expression expression) {
        // We do NOT check for null here because "return;" is valid and means no expression!
        this.expression = expression;
    }

    public Expression getExpression() {
        return this.expression;
    }

    @Override
    public String toString() {
        if (expression == null) {
            return "Return[]";
        }
        return "Return[" + expression.toString() + "]";
    }
}
