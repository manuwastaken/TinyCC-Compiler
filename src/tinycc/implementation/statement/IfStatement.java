package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;

public class IfStatement extends Statement {
    private final Expression condition;
    private final Statement thenStatement;
    private final Statement elseStatement; // Can be null

    public IfStatement(Expression condition, Statement thenStatement, Statement elseStatement) {
        if (condition == null || thenStatement == null) {
            throw new IllegalArgumentException("Condition and Then statement cannot be null");
        }
        this.condition = condition;
        this.thenStatement = thenStatement;
        this.elseStatement = elseStatement;
    }

    public Expression getCondition() {
        return this.condition;
    }

    public Statement getThenStatement() {
        return this.thenStatement;
    }

    public Statement getElseStatement() {
        return this.elseStatement;
    }

    @Override
    public String toString() {
        if (elseStatement == null) {
            return "If[" + condition.toString() + "," + thenStatement.toString() + "]";
        }
        return "If[" + condition.toString() + "," + thenStatement.toString() + "," + elseStatement.toString() + "]";
    }
}
