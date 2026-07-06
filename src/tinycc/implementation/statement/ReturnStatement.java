package tinycc.implementation.statement;

import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.Scope;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.Type;

public class ReturnStatement extends Statement {
    private final Expression expression;
    private final Locatable location;

    public ReturnStatement(Expression expression, Locatable location) {
        this.expression = expression;
        this.location = location;
    }

    public Expression getExpression() { return expression; }
    public Locatable getLocation() { return location; }

    @Override
    public String toString() {
        if (expression == null) {
            return "Return[]";
        }
        return "Return[" + expression.toString() + "]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        if (!currentFunction.isFunctionType()) {
            return;
        }
        FunctionType ft = (FunctionType) currentFunction;
        Type returnType = ft.getReturnType();

        if (returnType.isVoid()) {
            if (expression != null) {
                diag.printError(location, "Void function should not return a value");
            }
        } else {
            if (expression == null) {
                diag.printError(location, "Non-void function must return a value");
                return;
            }
            Type exprType = expression.checkSemantics(scope, diag);
            boolean compatible = false;
            if (returnType.equals(exprType)) {
                compatible = true;
            } else if (returnType.isIntegerType() && exprType.isIntegerType()) {
                compatible = true;
            } else if (returnType.isPointerType() && exprType.isPointerType() &&
                    (returnType.getPointsTo().isVoid() || exprType.getPointsTo().isVoid())) {
                compatible = true;
            } else if (returnType.isPointerType() && expression.isNullPointerConstant()) {
                compatible = true;
            }
            if (!compatible) {
                diag.printError(location, "Incompatible return type");
            }
        }
    }
}