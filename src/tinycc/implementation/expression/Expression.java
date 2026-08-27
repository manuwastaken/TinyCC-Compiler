package tinycc.implementation.expression;

import tinycc.implementation.type.Type;
import tinycc.diagnostic.Locatable;

public abstract class Expression {
    private Type type;

    public abstract String toString();

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public abstract Locatable getLocatable();

    public boolean isLValue() {
        return false;
    }
}