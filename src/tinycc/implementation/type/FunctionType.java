package tinycc.implementation.type;

import java.util.List;

public class FunctionType extends Type {
    private final Type returnType;
    private final List<Type> parameters;

    public FunctionType(Type returnType, List<Type> parameters) {
        this.returnType = returnType;
        this.parameters = parameters;
    }

    public Type getReturnType() {
        return returnType;
    }

    public List<Type> getParameters() {
        return parameters;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("FunctionType[").append(returnType.toString());
        for (Type param : parameters) {
            sb.append(", ").append(param.toString());
        }
        sb.append("]");
        return sb.toString();
    }
}