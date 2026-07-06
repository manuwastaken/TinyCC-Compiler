package tinycc.implementation.expression;

import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.DeclarationInfo;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.PointerType;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;
import tinycc.util.Util;

public class PrimaryExp extends Expression {

    public enum Kind { VAR, INT_CONST, CHAR_CONST, STRING_CONST }

    private final Kind kind;
    private final String text;
    private final Token token;
    private DeclarationInfo declaration;

    public PrimaryExp(Kind kind, Token token) {
        if (token == null || kind == null) {
            throw new IllegalArgumentException("Kind and Token cannot be null");
        }
        this.kind = kind;
        this.text = token.getText();
        this.token = token;
        setLocation(token);
    }

    public Kind getKind() { return kind; }
    public String getText() { return text; }
    public Token getToken() { return token; }
    public DeclarationInfo getDeclaration() { return declaration; }
    public void setDeclaration(DeclarationInfo declaration) { this.declaration = declaration; }

    @Override
    public String toString() {
        switch (kind) {
            case VAR:          return "Var_" + text;
            case INT_CONST:    return "Const_" + text;
            case CHAR_CONST:   return "Const_" + Util.escapeString(text, '\'');
            case STRING_CONST: return "Const_" + Util.escapeString(text, '"');
            default:           throw new AssertionError("Unknown kind: " + kind);
        }
    }

    @Override
    public Type checkSemantics(Scope scope, Diagnostic diag) {
        Type intType = new BaseType(BaseType.Kind.INT);
        switch (kind) {
            case VAR:
                DeclarationInfo decl = scope.lookup(text);
                if (decl == null) {
                    diag.printError(token, "Undefined variable: " + text);
                    setType(intType);
                    return intType;
                }
                this.declaration = decl;
                setType(decl.getType());
                return getType();
            case INT_CONST:
            case CHAR_CONST:
                setType(intType);
                return intType;
            case STRING_CONST:
                Type stringType = new PointerType(new BaseType(BaseType.Kind.CHAR));
                setType(stringType);
                return stringType;
            default:
                throw new AssertionError("Unknown kind: " + kind);
        }
    }

    @Override
    public boolean isLValue() {
        return kind == Kind.VAR;
    }

    @Override
    public boolean isNullPointerConstant() {
        if (kind == Kind.INT_CONST) {
            try {
                return Integer.parseInt(text) == 0;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return false;
    }
}