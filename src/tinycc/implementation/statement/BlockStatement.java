package tinycc.implementation.statement;

import java.util.List;

public class BlockStatement extends Statement {
    private final List<Statement> statements;

    public BlockStatement(List<Statement> statements) {
        if (statements == null) {
            throw new IllegalArgumentException("Statements cannot be null");
        }
        this.statements = List.copyOf(statements);
    }

    public List<Statement> getStatements() {
        return this.statements;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Block[");
        for (int i = 0; i < statements.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(statements.get(i).toString());
        }
        sb.append("]");
        return sb.toString();
    }
}
