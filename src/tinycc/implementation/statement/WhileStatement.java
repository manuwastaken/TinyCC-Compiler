package tinycc.implementation.statement;

import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.Scope;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.Type;

public class WhileStatement extends Statement {
    private final Expression condition;
    private final Statement body;

    public WhileStatement(Expression condition, Statement body) {
        if (condition == null || body == null) {
            throw new IllegalArgumentException("Condition and Body cannot be null");
        }
        this.condition = condition;
        this.body = body;
    }

    public Expression getCondition() { return condition; }
    public Statement getBody() { return body; }

    @Override
    public String toString() {
        return "While[" + condition.toString() + ", " + body.toString() + "]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        Type condType = condition.checkSemantics(scope, diag);
        if (!condType.isScalar()) {
            diag.printError(condition.getLocation(), "While condition must have scalar type");
        }
        body.checkSemantics(scope, currentFunction, diag);
    }
}