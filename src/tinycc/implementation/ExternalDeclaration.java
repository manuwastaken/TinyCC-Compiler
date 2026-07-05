package tinycc.implementation;

import java.util.List;

import tinycc.implementation.statement.Statement;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;

public class ExternalDeclaration {
    private final Type type;
    private final Token name;
    private final List<Token> parameterNames;
    private final Statement body;

    public ExternalDeclaration(final Type type, final Token name, final List<Token> parameterNames,
            final Statement body) {
        this.type = type;
        this.name = name;
        this.parameterNames = parameterNames;
        this.body = body;
    }

    public Type getType() {
        return this.type;
    }

    public Token getName() {
        return this.name;
    }

    public List<Token> getParameterNames() {
        return this.parameterNames;
    }

    public Statement getBody() {
        return this.body;
    }
}
