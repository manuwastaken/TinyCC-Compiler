package tinycc.implementation.expression;

import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.DeclarationInfo;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.PointerType;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;
import tinycc.util.Util;
import tinycc.asmgen.AsmGen;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.MemoryInstruction;
import tinycc.asmgen.ImmediateInstruction;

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

    @Override
    public void generateCode(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        switch (kind) {
            case VAR:
                if (declaration == null) {
                    throw new IllegalStateException("Variable not resolved: " + text);
                }
                if (declaration.isFunction()) {
                    throw new UnsupportedOperationException("Function pointers not supported");
                }
                boolean isChar = getType().equals(new BaseType(BaseType.Kind.CHAR));
                if (ctx.hasLocal(text)) {
                    int offset = ctx.getLocalOffset(text);
                    if (isChar) {
                        asm.emitInstruction(MemoryInstruction.LBU, target, null, offset, GPRegister.S0);
                    } else {
                        asm.emitInstruction(MemoryInstruction.LW, target, null, offset, GPRegister.S0);
                    }
                } else {
                    asm.emitInstruction(MemoryInstruction.LA, target, ctx.getGlobalLabel(text), GPRegister.ZERO);
                    if (isChar) {
                        asm.emitInstruction(MemoryInstruction.LBU, target, null, 0, target);
                    } else {
                        asm.emitInstruction(MemoryInstruction.LW, target, null, 0, target);
                    }
                }
                break;
            case INT_CONST:
                int value = Integer.parseInt(text);
                asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, value);
                break;
            case CHAR_CONST:
                char c = parseCharConstant(text);
                asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, (int) c);
                break;
            case STRING_CONST:
                asm.emitInstruction(MemoryInstruction.LA, target, ctx.getStringLabel(text), GPRegister.ZERO);
                break;
        }
    }

    private char parseCharConstant(String text) {
        if (text.length() >= 2 && text.startsWith("'") && text.endsWith("'")) {
            text = text.substring(1, text.length() - 1);
        }
        if (text.length() == 2 && text.charAt(0) == '\\') {
            switch (text.charAt(1)) {
                case 'n': return '\n';
                case 't': return '\t';
                case 'r': return '\r';
                case '0': return '\0';
                case '\'': return '\'';
                case '\\': return '\\';
                default: return text.charAt(1);
            }
        }
        if (text.length() == 1) {
            return text.charAt(0);
        }
        throw new IllegalArgumentException("Invalid character constant: " + text);
    }
}