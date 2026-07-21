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

public class WhileStatement extends Statement {
    private final Expression condition;
    private final Statement body;

    public WhileStatement(Expression condition, Statement body) {
        if (condition == null || body == null) {
            throw new IllegalArgumentException("Condition and Body cannot be null");
        }
        this.condition = condition;
        this.body = body;
    }

    public Expression getCondition() { return condition; }
    public Statement getBody() { return body; }

    @Override
    public String toString() {
        return "While[" + condition.toString() + ", " + body.toString() + "]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        Type condType = condition.checkSemantics(scope, diag);
        if (!condType.isScalar()) {
            diag.printError(condition.getLocation(), "While condition must have scalar type");
        }
        body.checkSemantics(scope, currentFunction, diag);
    }

    @Override
    public void generateCode(CodeGenContext ctx) {
        AsmGen asm = ctx.getAsmGen();
        TextLabel loopLabel = asm.makeUniqueTextLabel("while_loop");
        TextLabel endLabel = asm.makeUniqueTextLabel("while_end");

        asm.emitLabel(loopLabel);

        GPRegister condReg = ctx.allocTemp();
        condition.generateCode(ctx, condReg);
        asm.emitInstruction(BranchInstruction.BEQ, condReg, GPRegister.ZERO, endLabel);
        ctx.freeTemp(); // Free condition register before evaluating body

        body.generateCode(ctx);
        asm.emitInstruction(JumpInstruction.J, loopLabel);

        asm.emitLabel(endLabel);
    }
}