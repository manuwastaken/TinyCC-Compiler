package tinycc.implementation.expression;

import tinycc.parser.Token;
import tinycc.diagnostic.Locatable;

public class PrimaryExp extends Expression {
    public enum Kind { VAR, INT_CONST, CHAR_CONST, STRING_CONST }

    private final Kind kind;
    private final Token token;

    public PrimaryExp(Kind kind, Token token) {
        this.kind = kind;
        this.token = token;
    }

    public Kind getKind() {
        return kind;
    }

    public Token getToken() {
        return token;
    }

    public String getName() {
        return token.getText();
    }

    @Override
    public Locatable getLocatable() {
        return token;
    }

    @Override
    public boolean isLValue() {
        return kind == Kind.VAR;
    }

    @Override
    public String toString() {
        switch (kind) {
            case VAR:
                return "Var_" + token.getText();
            case INT_CONST:
                return "Const_" + token.getText();
            case CHAR_CONST:
                return "Const_" + token.toString();
            case STRING_CONST:
                return "Const_" + token.toString();
            default:
                throw new IllegalStateException();
        }
    }
}