package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;

public class DeclarationStatement extends Statement {
    private final Type type;
    private final String name;
    private final Expression initializer;

    public DeclarationStatement(final Type type, final Token name, final Expression initializer) {
        if (type == null || name == null) {
            throw new IllegalArgumentException("Type and name cannot be null");
        }
        this.type = type;
        this.name = name.getText();
        this.initializer = initializer;
    }

    public Type getType() {
        return this.type;
    }

    public String getName() {
        return this.name;
    }

    public Expression getInitializer() {
        return this.initializer;
    }

    @Override
    public String toString() {
        if (initializer == null) {
            return "Declaration_" + name + "[" + type.toString() + "]";
        }
        return "Declaration_" + name + "[" + type.toString() + ", " + initializer.toString() + "]";
    }
}
