package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;

public class WhileStatement extends Statement {
    private final Expression condition;
    private final Statement body;

    public WhileStatement(Expression condition, Statement body) {
        if (condition == null || body == null) {
            throw new IllegalArgumentException("Condition and Body cannot be null");
        }
        this.condition = condition;
        this.body = body;
    }

    public Expression getCondition() {
        return this.condition;
    }

    public Statement getBody() {
        return this.body;
    }

    @Override
    public String toString() {
        return "While[" + condition.toString() + ", " + body.toString() + "]";
    }
}
