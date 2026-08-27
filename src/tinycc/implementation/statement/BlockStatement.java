package tinycc.implementation.statement;

import java.util.List;

public class BlockStatement extends Statement {
    private final List<Statement> statements;

    public BlockStatement(List<Statement> statements) {
        this.statements = statements;
    }

    public List<Statement> getStatements() {
        return statements;
    }

    @Override
    public String toString() {
        if (statements.isEmpty()) {
            return "Block[]";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Block[");
        for (int i = 0; i < statements.size(); i++) {
            sb.append(statements.get(i).toString());
            if (i < statements.size() - 1) sb.append(", ");
        }
        sb.append("]");
        return sb.toString();
    }
}