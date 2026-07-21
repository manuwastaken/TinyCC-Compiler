package tinycc.implementation.statement;

import tinycc.asmgen.GPRegister;
import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.Type;

public class ExpressionStatement extends Statement {
    private final Expression expression;

    public ExpressionStatement(Expression expression) {
        if (expression == null) {
            throw new IllegalArgumentException("Expression cannot be null");
        }
        this.expression = expression;
    }

    public Expression getExpression() { return expression; }

    @Override
    public String toString() {
        return expression.toString();
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        expression.checkSemantics(scope, diag);
    }

    @Override
    public void generateCode(CodeGenContext ctx) {
        GPRegister temp = ctx.allocTemp();
        expression.generateCode(ctx, temp);
        ctx.freeTemp();
    }

}