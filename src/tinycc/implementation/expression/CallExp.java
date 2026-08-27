package tinycc.implementation.expression;

import java.util.List;
import tinycc.parser.Token;
import tinycc.diagnostic.Locatable;

public class CallExp extends Expression {
    private final Expression callee;
    private final List<Expression> arguments;
    private final Token token;

    public CallExp(Expression callee, List<Expression> arguments, Token token) {
        this.callee = callee;
        this.arguments = arguments;
        this.token = token;
    }

    public Expression getCallee() {
        return callee;
    }

    public List<Expression> getArguments() {
        return arguments;
    }

    @Override
    public Locatable getLocatable() {
        return token;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Call[").append(callee.toString());
        for (Expression arg : arguments) {
            sb.append(", ").append(arg.toString());
        }
        sb.append("]");
        return sb.toString();
    }
}