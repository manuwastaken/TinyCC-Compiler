package tinycc.implementation.type;

public abstract class Type {
    public abstract String toString();

    public boolean isInteger() {
        return this instanceof BaseType && ((BaseType) this).getKind() != BaseType.Kind.VOID;
    }

    public boolean isVoid() {
        return this instanceof BaseType && ((BaseType) this).getKind() == BaseType.Kind.VOID;
    }

    public boolean isScalar() {
        return isInteger() || this instanceof PointerType;
    }

    public boolean isComplete() {
        if (this instanceof BaseType) {
            return ((BaseType) this).getKind() != BaseType.Kind.VOID;
        }
        return true;
    }

    public boolean isPointer() {
        return this instanceof PointerType;
    }

    public boolean isFunction() {
        return this instanceof FunctionType;
    }

    public int getSize() {
        if (this instanceof BaseType) {
            BaseType.Kind kind = ((BaseType) this).getKind();
            if (kind == BaseType.Kind.CHAR) return 1;
            if (kind == BaseType.Kind.INT) return 4;
        } else if (this instanceof PointerType) {
            return 4;
        }
        return 4;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Type)) return false;
        return toString().equals(((Type) obj).toString());
    }

    @Override
    public int hashCode() {
        return toString().hashCode();
    }
}