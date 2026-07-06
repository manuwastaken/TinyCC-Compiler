package tinycc.implementation;

import tinycc.implementation.type.Type;
import tinycc.parser.Token;

public class DeclarationInfo {
    private final String name;
    private final Type type;
    private final Token token;
    private final boolean isFunction;
    private final boolean isDefinition;
    private final boolean isParameter;
    private final int uniqueId;
    private static int nextId = 0;

    public DeclarationInfo(String name, Type type, Token token, boolean isFunction, boolean isDefinition, boolean isParameter) {
        this.name = name;
        this.type = type;
        this.token = token;
        this.isFunction = isFunction;
        this.isDefinition = isDefinition;
        this.isParameter = isParameter;
        this.uniqueId = nextId++;
    }

    public String getName() { return name; }
    public Type getType() { return type; }
    public Token getToken() { return token; }
    public boolean isFunction() { return isFunction; }
    public boolean isDefinition() { return isDefinition; }
    public boolean isParameter() { return isParameter; }
    public int getUniqueId() { return uniqueId; }
    public String getUniqueName() { return name + "_" + uniqueId; }

    @Override
    public String toString() {
        return name + "(" + type + ")";
    }
}
