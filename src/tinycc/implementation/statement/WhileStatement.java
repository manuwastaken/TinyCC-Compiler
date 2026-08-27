package tinycc.implementation.statement;

import tinycc.implementation.expression.Expression;
import tinycc.parser.Token;

public class WhileStatement extends Statement {
    private final Expression condition;
    private final Statement body;
    private final Expression invariant;
    private final Expression term;
    private final Token loopBound;
    private final boolean annotated;

    public WhileStatement(Expression condition, Statement body) {
        this.condition = condition;
        this.body = body;
        this.invariant = null;
        this.term = null;
        this.loopBound = null;
        this.annotated = false;
    }

    public WhileStatement(Expression condition, Statement body, Expression invariant, Expression term, Token loopBound) {
        this.condition = condition;
        this.body = body;
        this.invariant = invariant;
        this.term = term;
        this.loopBound = loopBound;
        this.annotated = true;
    }

    public Expression getCondition() {
        return condition;
    }

    public Statement getBody() {
        return body;
    }

    public Expression getInvariant() {
        return invariant;
    }

    public Expression getTerm() {
        return term;
    }

    public Token getLoopBound() {
        return loopBound;
    }

    public boolean isAnnotated() {
        return annotated;
    }

    @Override
    public String toString() {
        if (!annotated) {
            return "While[" + condition.toString() + ", " + body.toString() + "]";
        }
        StringBuilder sb = new StringBuilder();
        if (loopBound != null) {
            sb.append("While_").append(loopBound.getText());
        } else {
            sb.append("While");
        }
        sb.append("[").append(condition.toString()).append(", ").append(body.toString());
        if (invariant != null) {
            sb.append(", ").append(invariant.toString());
        }
        if (term != null) {
            sb.append(", ").append(term.toString());
        }
        sb.append("]");
        return sb.toString();
    }
}