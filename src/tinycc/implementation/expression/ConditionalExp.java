package tinycc.implementation.expression;

public class ConditionalExp extends Expression {
    private final Expression condition;
    private final Expression consequence;
    private final Expression alternative;

    public ConditionalExp(final Expression condition, final Expression consequence, final Expression alternative) {
        if (condition == null || consequence == null || alternative == null) {
            throw new IllegalArgumentException("Condition, consequence and alternative cannot be null");
        }
        this.condition = condition;
        this.consequence = consequence;
        this.alternative = alternative;
    }

    @Override
    public String toString() {
        return "Conditional[" + condition.toString() + ", " + consequence.toString() + ", " + alternative.toString()
                + "]";
    }
}
