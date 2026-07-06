package tinycc.implementation.type;

import java.util.List;
import java.util.Objects;

public class FunctionType extends Type {

    private final Type returnType;
    private final List<Type> parameterTypes;

    public FunctionType(Type returnType, List<Type> parameterTypes) {
        if (returnType == null || parameterTypes == null) {
            throw new IllegalArgumentException("Return type and parameter list cannot be null");
        }
        this.returnType = returnType;
        this.parameterTypes = List.copyOf(parameterTypes);
    }

    @Override
    public Type getReturnType() {
        return this.returnType;
    }

    @Override
    public List<Type> getParameterTypes() {
        return this.parameterTypes;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("FunctionType[");
        sb.append(returnType.toString());
        for (int i = 0; i < parameterTypes.size(); i++) {
            sb.append(",");
            sb.append(parameterTypes.get(i).toString());
        }
        sb.append("]");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof FunctionType)) return false;
        FunctionType other = (FunctionType) obj;
        return this.returnType.equals(other.returnType)
                && this.parameterTypes.equals(other.parameterTypes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(returnType, parameterTypes);
    }

    @Override
    public boolean isIntegerType() { return false; }

    @Override
    public boolean isPointerType() { return false; }

    @Override
    public boolean isComplete() { return false; }

    @Override
    public boolean isScalar() { return false; }

    @Override
    public boolean isVoid() { return false; }

    @Override
    public boolean isFunctionType() { return true; }

    @Override
    public int getSize() {
        throw new UnsupportedOperationException("Function type has no size");
    }
}