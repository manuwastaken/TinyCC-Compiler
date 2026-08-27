package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;
import tinycc.diagnostic.Locatable;

public class ReturnStatement extends Statement {
    private final Expression expression;
    private final Locatable loc;

    public ReturnStatement(Expression expression, Locatable loc) {
        this.expression = expression;
        this.loc = loc;
    }

    public Expression getExpression() {
        return expression;
    }

    public Locatable getLocatable() {
        return loc;
    }

    @Override
    public String toString() {
        if (expression != null) {
            return "Return[" + expression.toString() + "]";
        }
        return "Return[]";
    }
}