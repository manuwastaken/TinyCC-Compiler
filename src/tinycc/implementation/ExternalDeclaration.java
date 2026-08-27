package tinycc.implementation;

import java.util.List;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;
import tinycc.implementation.statement.Statement;

public class ExternalDeclaration {
    private final Type type;
    private final Token name;
    private final List<Token> parameterNames;
    private final Statement body;

    public ExternalDeclaration(Type type, Token name, List<Token> parameterNames, Statement body) {
        this.type = type;
        this.name = name;
        this.parameterNames = parameterNames;
        this.body = body;
    }

    public Type getType() {
        return type;
    }

    public Token getName() {
        return name;
    }

    public List<Token> getParameterNames() {
        return parameterNames;
    }

    public Statement getBody() {
        return body;
    }

    public boolean isFunctionDefinition() {
        return body != null;
    }

    public boolean isFunctionDeclaration() {
        return type instanceof tinycc.implementation.type.FunctionType && body == null;
    }

    public boolean isGlobalVariable() {
        return !(type instanceof tinycc.implementation.type.FunctionType);
    }
}