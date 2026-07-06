package tinycc.implementation.type;

import java.util.Objects;

public class BaseType extends Type {

    public enum Kind { CHAR, INT, VOID }

    private final Kind kind;

    public BaseType(Kind kind) {
        if (kind == null) {
            throw new IllegalArgumentException("Kind cannot be null");
        }
        this.kind = kind;
    }

    public Kind getKind() {
        return this.kind;
    }

    @Override
    public String toString() {
        switch (kind) {
            case CHAR: return "Type_char";
            case INT:  return "Type_int";
            case VOID: return "Type_void";
            default:   throw new AssertionError("Unknown kind: " + kind);
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof BaseType)) return false;
        BaseType other = (BaseType) obj;
        return this.kind == other.kind;
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind);
    }

    @Override
    public boolean isIntegerType() {
        return kind == Kind.CHAR || kind == Kind.INT;
    }

    @Override
    public boolean isPointerType() {
        return false;
    }

    @Override
    public boolean isComplete() {
        return kind != Kind.VOID;
    }

    @Override
    public boolean isScalar() {
        return isIntegerType();
    }

    @Override
    public boolean isVoid() {
        return kind == Kind.VOID;
    }

    @Override
    public boolean isFunctionType() {
        return false;
    }

    @Override
    public int getSize() {
        switch (kind) {
            case CHAR: return 1;
            case INT:  return 4;
            case VOID: throw new UnsupportedOperationException("void has no size");
            default:   throw new AssertionError("Unknown kind: " + kind);
        }
    }
}