package tinycc.implementation.expression;

import java.util.List;

import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.Type;

public class CallExp extends Expression {
    private final Expression callee;
    private final List<Expression> arguments;

    public CallExp(Expression callee, List<Expression> arguments, Locatable loc) {
        if (callee == null || arguments == null || loc == null) {
            throw new IllegalArgumentException("Callee, arguments list, and location cannot be null");
        }
        this.callee = callee;
        this.arguments = List.copyOf(arguments);
        setLocation(loc);
    }

    public Expression getCallee() { return callee; }
    public List<Expression> getArguments() { return arguments; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Call[");
        sb.append(callee.toString());
        for (int i = 0; i < arguments.size(); i++) {
            sb.append(", ");
            sb.append(arguments.get(i).toString());
        }
        sb.append("]");
        return sb.toString();
    }

    @Override
    public Type checkSemantics(Scope scope, Diagnostic diag) {
        Type calleeType = callee.checkSemantics(scope, diag);
        Type intType = new BaseType(BaseType.Kind.INT);

        if (!calleeType.isFunctionType()) {
            diag.printError(getLocation(), "Callee is not a function");
            setType(intType);
            return intType;
        }

        FunctionType ft = (FunctionType) calleeType;
        List<Type> paramTypes = ft.getParameterTypes();

        if (arguments.size() != paramTypes.size()) {
            diag.printError(getLocation(),
                    "Function expects " + paramTypes.size() + " arguments but got " + arguments.size());
        }

        int minArgs = Math.min(arguments.size(), paramTypes.size());
        for (int i = 0; i < minArgs; i++) {
            Type argType = arguments.get(i).checkSemantics(scope, diag);
            Type paramType = paramTypes.get(i);

            boolean compatible = false;
            if (paramType.equals(argType)) {
                compatible = true;
            } else if (paramType.isIntegerType() && argType.isIntegerType()) {
                compatible = true;
            } else if (paramType.isPointerType() && argType.isPointerType() &&
                    (paramType.getPointsTo().isVoid() || argType.getPointsTo().isVoid())) {
                compatible = true;
            } else if (paramType.isPointerType() && arguments.get(i).isNullPointerConstant()) {
                compatible = true;
            }

            if (!compatible) {
                diag.printError(getLocation(), "Incompatible argument type for parameter " + (i + 1));
            }
        }

        setType(ft.getReturnType());
        return ft.getReturnType();
    }

    @Override
    public boolean isLValue() {
        return false;
    }
}