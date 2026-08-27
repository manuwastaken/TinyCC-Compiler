package tinycc.implementation.expression;

import tinycc.parser.Token;
import tinycc.diagnostic.Locatable;

public class ConditionalExp extends Expression {
    private final Expression condition;
    private final Expression consequence;
    private final Expression alternative;
    private final Token token;

    public ConditionalExp(Expression condition, Expression consequence, Expression alternative, Token token) {
        this.condition = condition;
        this.consequence = consequence;
        this.alternative = alternative;
        this.token = token;
    }

    public Expression getCondition() {
        return condition;
    }

    public Expression getConsequence() {
        return consequence;
    }

    public Expression getAlternative() {
        return alternative;
    }

    @Override
    public Locatable getLocatable() {
        return token;
    }

    @Override
    public String toString() {
        return "Conditional[" + condition.toString() + ", " + consequence.toString() + ", " + alternative.toString() + "]";
    }
}