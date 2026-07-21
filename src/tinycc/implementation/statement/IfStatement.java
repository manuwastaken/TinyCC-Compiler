package tinycc.implementation.statement;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.BranchInstruction;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.JumpInstruction;
import tinycc.asmgen.TextLabel;
import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.type.Type;

public class IfStatement extends Statement {
    private final Expression condition;
    private final Statement thenStatement;
    private final Statement elseStatement;

    public IfStatement(Expression condition, Statement thenStatement, Statement elseStatement) {
        if (condition == null || thenStatement == null) {
            throw new IllegalArgumentException("Condition and Then statement cannot be null");
        }
        this.condition = condition;
        this.thenStatement = thenStatement;
        this.elseStatement = elseStatement;
    }

    public Expression getCondition() { return condition; }
    public Statement getThenStatement() { return thenStatement; }
    public Statement getElseStatement() { return elseStatement; }

    @Override
    public String toString() {
        if (elseStatement == null) {
            return "If[" + condition.toString() + "," + thenStatement.toString() + "]";
        }
        return "If[" + condition.toString() + "," + thenStatement.toString() + "," + elseStatement.toString() + "]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        Type condType = condition.checkSemantics(scope, diag);
        if (!condType.isScalar()) {
            diag.printError(condition.getLocation(), "Condition must have scalar type");
        }
        thenStatement.checkSemantics(scope, currentFunction, diag);
        if (elseStatement != null) {
            elseStatement.checkSemantics(scope, currentFunction, diag);
        }
    }

    @Override
    public void generateCode(CodeGenContext ctx) {
        AsmGen asm = ctx.getAsmGen();
        GPRegister condReg = ctx.allocTemp();

        condition.generateCode(ctx, condReg);

        if (elseStatement != null) {
            TextLabel elseLabel = asm.makeUniqueTextLabel("if_else");
            TextLabel endLabel = asm.makeUniqueTextLabel("if_end");

            asm.emitInstruction(BranchInstruction.BEQ, condReg, GPRegister.ZERO, elseLabel);
            ctx.freeTemp(); // Immediately free register after testing condition

            thenStatement.generateCode(ctx);
            asm.emitInstruction(JumpInstruction.J, endLabel);

            asm.emitLabel(elseLabel);
            elseStatement.generateCode(ctx);

            asm.emitLabel(endLabel);
        } else {
            TextLabel endLabel = asm.makeUniqueTextLabel("if_end");

            asm.emitInstruction(BranchInstruction.BEQ, condReg, GPRegister.ZERO, endLabel);
            ctx.freeTemp(); // Immediately free register after testing condition

            thenStatement.generateCode(ctx);

            asm.emitLabel(endLabel);
        }
    }
}