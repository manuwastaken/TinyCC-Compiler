package tinycc.implementation.statement;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.MemoryInstruction;
import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.DeclarationInfo;
import tinycc.implementation.Scope;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.Type;
import tinycc.parser.Token;

public class DeclarationStatement extends Statement {
    private final Type type;
    private final String name;
    private final Expression initializer;
    private final Token nameToken;

    public DeclarationStatement(Type type, Token name, Expression initializer) {
        if (type == null || name == null) {
            throw new IllegalArgumentException("Type and name cannot be null");
        }
        this.type = type;
        this.name = name.getText();
        this.initializer = initializer;
        this.nameToken = name;
    }

    public Type getType() { return type; }
    public String getName() { return name; }
    public Expression getInitializer() { return initializer; }
    public Token getNameToken() { return nameToken; }

    @Override
    public String toString() {
        if (initializer == null) {
            return "Declaration_" + name + "[" + type.toString() + "]";
        }
        return "Declaration_" + name + "[" + type.toString() + ", " + initializer.toString() + "]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        if (type.isVoid()) {
            diag.printError(nameToken, "Variable '" + name + "' declared with void type");
        }

        if (initializer != null) {
            Type initType = initializer.checkSemantics(scope, diag);
            boolean compatible = false;
            if (type.equals(initType)) {
                compatible = true;
            } else if (type.isIntegerType() && initType.isIntegerType()) {
                compatible = true;
            } else if (type.isPointerType() && initType.isPointerType() &&
                    (type.getPointsTo().isVoid() || initType.getPointsTo().isVoid())) {
                compatible = true;
            } else if (type.isPointerType() && initializer.isNullPointerConstant()) {
                compatible = true;
            }
            if (!compatible) {
                diag.printError(nameToken, "Incompatible initializer type for '" + name + "'");
            }
        }

        if (!scope.declare(name, new DeclarationInfo(name, type, nameToken, false, false, false))) {
            diag.printError(nameToken, "Redeclaration of '" + name + "' in same scope");
        }
    }

    @Override
    public void generateCode(CodeGenContext ctx) {
        if (initializer != null) {
            AsmGen asm = ctx.getAsmGen();
            GPRegister initReg = ctx.allocTemp();
            initializer.generateCode(ctx, initReg);

            int offset = ctx.getLocalOffset(name);
            if (type.equals(new tinycc.implementation.type.BaseType(tinycc.implementation.type.BaseType.Kind.CHAR))) {
                asm.emitInstruction(MemoryInstruction.SB, initReg, null, offset, GPRegister.S0);
            } else {
                asm.emitInstruction(MemoryInstruction.SW, initReg, null, offset, GPRegister.S0);
            }
            ctx.freeTemp();
        }
    }
}