package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;

public class IfStatement extends Statement {
    private final Expression condition;
    private final Statement consequence;
    private final Statement alternative;

    public IfStatement(Expression condition, Statement consequence, Statement alternative) {
        this.condition = condition;
        this.consequence = consequence;
        this.alternative = alternative;
    }

    public Expression getCondition() {
        return condition;
    }

    public Statement getConsequence() {
        return consequence;
    }

    public Statement getAlternative() {
        return alternative;
    }

    @Override
    public String toString() {
        if (alternative != null) {
            return "If[" + condition.toString() + ", " + consequence.toString() + ", " + alternative.toString() + "]";
        }
        return "If[" + condition.toString() + ", " + consequence.toString() + "]";
    }
}