package tinycc.implementation.expression;

import java.util.List;

public class CallExp extends Expression {
    private final Expression callee;
    private final List<Expression> arguments;

    public CallExp(Expression callee, List<Expression> arguments) {
        if (callee == null || arguments == null) {
            throw new IllegalArgumentException("Callee and arguments list cannot be null");
        }
        this.callee = callee;
        this.arguments = List.copyOf(arguments); // Defensive copy to prevent mutations
    }

    public Expression getCallee() {
        return this.callee;
    }

    public List<Expression> getArguments() {
        return this.arguments;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Call[");
        sb.append(callee.toString());

        for (int i = 0; i < arguments.size(); i++) {
            sb.append(", ");
            sb.append(arguments.get(i).toString());
        }

        sb.append("]");
        return sb.toString();
    }
}