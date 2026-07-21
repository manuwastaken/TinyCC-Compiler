package tinycc.implementation.expression;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.BranchInstruction;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.JumpInstruction;
import tinycc.asmgen.TextLabel;
import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.type.Type;

public class ConditionalExp extends Expression {
    private final Expression condition;
    private final Expression consequence;
    private final Expression alternative;

    public ConditionalExp(Expression condition, Expression consequence, Expression alternative, Locatable loc) {
        if (condition == null || consequence == null || alternative == null || loc == null) {
            throw new IllegalArgumentException("Condition, consequence, alternative and location cannot be null");
        }
        this.condition = condition;
        this.consequence = consequence;
        this.alternative = alternative;
        setLocation(loc);
    }

    @Override
    public String toString() {
        return "Conditional[" + condition.toString() + ", " + consequence.toString() + ", " + alternative.toString() + "]";
    }

    @Override
    public Type checkSemantics(Scope scope, Diagnostic diag) {
        Type condType = condition.checkSemantics(scope, diag);
        if (!condType.isScalar()) {
            diag.printError(getLocation(), "Condition must be scalar");
        }
        Type consType = consequence.checkSemantics(scope, diag);
        //Type altType = alternative.checkSemantics(scope, diag);
        setType(consType);
        return consType;
    }

    @Override
    public boolean isLValue() {
        return false;
    }

    @Override
    public void generateCode(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        TextLabel elseLabel = asm.makeUniqueTextLabel("cond_else");
        TextLabel endLabel = asm.makeUniqueTextLabel("cond_end");

        condition.generateCode(ctx, target);
        asm.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, elseLabel);

        consequence.generateCode(ctx, target);
        asm.emitInstruction(JumpInstruction.J, endLabel);

        asm.emitLabel(elseLabel);
        alternative.generateCode(ctx, target);

        asm.emitLabel(endLabel);
    }
}