package tinycc.implementation.statement;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.ImmediateInstruction;
import tinycc.asmgen.JumpRegisterInstruction;
import tinycc.asmgen.MemoryInstruction;
import tinycc.asmgen.RegisterInstruction;
import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Compiler;
import tinycc.implementation.Scope;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.Type;

public class ReturnStatement extends Statement {
    private final Expression expression;
    private final Locatable location;

    public ReturnStatement(Expression expression, Locatable location) {
        this.expression = expression;
        this.location = location;
    }

    public Expression getExpression() {
        return expression;
    }

    public Locatable getLocation() {
        return location;
    }

    @Override
    public String toString() {
        if (expression == null) {
            return "Return[]";
        }
        return "Return[" + expression.toString() + "]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        if (!currentFunction.isFunctionType()) {
            return;
        }
        FunctionType ft = (FunctionType) currentFunction;
        Type returnType = ft.getReturnType();

        if (returnType.isVoid()) {
            if (expression != null) {
                diag.printError(location, "Void function should not return a value");
            }
        } else {
            if (expression == null) {
                diag.printError(location, "Non-void function must return a value");
                return;
            }
            Type exprType = expression.checkSemantics(scope, diag);
            boolean compatible = false;
            if (returnType.equals(exprType)) {
                compatible = true;
            } else if (returnType.isIntegerType() && exprType.isIntegerType()) {
                compatible = true;
            } else if (returnType.isPointerType() && exprType.isPointerType() &&
                    (returnType.getPointsTo().isVoid() || exprType.getPointsTo().isVoid())) {
                compatible = true;
            } else if (returnType.isPointerType() && expression.isNullPointerConstant()) {
                compatible = true;
            }
            if (!compatible) {
                diag.printError(location, "Incompatible return type");
            }
        }
    }

    @Override
    public void generateCode(CodeGenContext ctx) {
        AsmGen asm = ctx.getAsmGen();
        
        if (expression != null) {
            GPRegister resultReg = ctx.allocTemp();
            expression.generateCode(ctx, resultReg);
            if (resultReg != GPRegister.A0) {
                asm.emitInstruction(RegisterInstruction.ADD, GPRegister.A0, resultReg, GPRegister.ZERO);
            }
            ctx.freeTemp();
        }

        // Correct RISC-V Epilogue sequence:
        // Restore RA and old S0 from S0 frame offset, restore SP, then return
        asm.emitInstruction(MemoryInstruction.LW, GPRegister.RA, null, -4, GPRegister.S0);
        asm.emitInstruction(MemoryInstruction.LW, GPRegister.S0, null, -8, GPRegister.S0);
        asm.emitInstruction(ImmediateInstruction.ADDI, GPRegister.SP, GPRegister.S0, 0);
        asm.emitInstruction(JumpRegisterInstruction.JR, GPRegister.RA);
    }
}