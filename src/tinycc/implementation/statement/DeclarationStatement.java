package tinycc.implementation.statement;

import tinycc.implementation.type.Type;
import tinycc.parser.Token;
import tinycc.implementation.expression.Expression;

public class DeclarationStatement extends Statement {
    private final Type type;
    private final Token name;
    private final Expression init;

    public DeclarationStatement(Type type, Token name, Expression init) {
        this.type = type;
        this.name = name;
        this.init = init;
    }

    public Type getType() {
        return type;
    }

    public Token getName() {
        return name;
    }

    public Expression getInit() {
        return init;
    }

    @Override
    public String toString() {
        if (init != null) {
            return "Declaration_" + name.getText() + "[" + type.toString() + ", " + init.toString() + "]";
        }
        return "Declaration_" + name.getText() + "[" + type.toString() + "]";
    }
}