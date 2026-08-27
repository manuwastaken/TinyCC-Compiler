package tinycc.implementation;

import tinycc.implementation.type.Type;
import tinycc.parser.Token;

public class DeclarationInfo {
    private final Type type;
    private final Token token;
    private final boolean isDefinition;

    public DeclarationInfo(Type type, Token token, boolean isDefinition) {
        this.type = type;
        this.token = token;
        this.isDefinition = isDefinition;
    }

    public Type getType() {
        return type;
    }

    public Token getToken() {
        return token;
    }

    public boolean isDefinition() {
        return isDefinition;
    }
}