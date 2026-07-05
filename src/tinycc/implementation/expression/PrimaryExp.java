package tinycc.implementation.expression;

import tinycc.parser.Token;
import tinycc.util.Util;

public class PrimaryExp extends Expression {

    public enum Kind {
        VAR,
        INT_CONST,
        CHAR_CONST,
        STRING_CONST
    }

    private final Kind kind;
    private final String text;

    public PrimaryExp(Kind kind, Token token) {
        if (token == null || kind == null) {
            throw new IllegalArgumentException("Kind and Token cannot be null");
        }
        this.kind = kind;
        this.text = token.getText();
    }

    public Kind getKind() {
        return this.kind;
    }

    public String getText() {
        return this.text;
    }

    @Override
    public String toString() {
        switch (this.kind) {
            case VAR:
                return "Var_" + text;
            case INT_CONST:
                return "Const_" + text;
            case CHAR_CONST:
                return "Const_" + Util.escapeString(text, '\'');
            case STRING_CONST:
                return "Const_" + Util.escapeString(text, '"');
            default:
                throw new AssertionError("Unknown primary expression kind: " + this.kind);
        }
    }
}
