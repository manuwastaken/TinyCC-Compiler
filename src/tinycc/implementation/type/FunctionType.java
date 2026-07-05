package tinycc.implementation.type;

import java.util.List;

public class FunctionType extends Type {

    private final Type returnType;
    private final List<Type> parameterTypes;

    public FunctionType(Type returnType, List<Type> parTypes) {
        if (returnType == null || parTypes == null) {
            throw new IllegalArgumentException("Return type and parameter list cannot be null");
        }
        this.returnType = returnType;
        this.parameterTypes = List.copyOf(parTypes);
    }

    public Type getReturnType() {
        return this.returnType;
    }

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
}
