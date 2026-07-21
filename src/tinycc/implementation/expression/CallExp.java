package tinycc.implementation.expression;

import java.util.List;

import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.Type;
import tinycc.asmgen.AsmGen;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.MemoryInstruction;
import tinycc.asmgen.RegisterInstruction;
import tinycc.asmgen.ImmediateInstruction;
import tinycc.asmgen.JumpInstruction;
import tinycc.asmgen.JumpRegisterInstruction;
import tinycc.asmgen.TextLabel;

public class CallExp extends Expression {
    private final Expression callee;
    private final List<Expression> arguments;

    public CallExp(Expression callee, List<Expression> arguments, Locatable loc) {
        if (callee == null || arguments == null || loc == null) {
            throw new IllegalArgumentException("Callee, arguments list, and location cannot be null");
        }
        this.callee = callee;
        this.arguments = List.copyOf(arguments);
        setLocation(loc);
    }

    public Expression getCallee() {
        return callee;
    }

    public List<Expression> getArguments() {
        return arguments;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Call[");
        sb.append(callee.toString());
        for (int i = 0; i < arguments.size(); i++) {
            sb.append(", ");
            sb.append(arguments.get(i).toString());
        }
        sb.append("]");
        return sb.toString();
    }

    @Override
    public Type checkSemantics(Scope scope, Diagnostic diag) {
        Type calleeType = callee.checkSemantics(scope, diag);
        Type intType = new BaseType(BaseType.Kind.INT);

        if (!calleeType.isFunctionType()) {
            diag.printError(getLocation(), "Callee is not a function");
            setType(intType);
            return intType;
        }

        FunctionType ft = (FunctionType) calleeType;
        List<Type> paramTypes = ft.getParameterTypes();

        if (arguments.size() != paramTypes.size()) {
            diag.printError(getLocation(),
                    "Function expects " + paramTypes.size() + " arguments but got " + arguments.size());
        }

        int minArgs = Math.min(arguments.size(), paramTypes.size());
        for (int i = 0; i < minArgs; i++) {
            Type argType = arguments.get(i).checkSemantics(scope, diag);
            Type paramType = paramTypes.get(i);

            boolean compatible = false;
            if (paramType.equals(argType)) {
                compatible = true;
            } else if (paramType.isIntegerType() && argType.isIntegerType()) {
                compatible = true;
            } else if (paramType.isPointerType() && argType.isPointerType() &&
                    (paramType.getPointsTo().isVoid() || argType.getPointsTo().isVoid())) {
                compatible = true;
            } else if (paramType.isPointerType() && arguments.get(i).isNullPointerConstant()) {
                compatible = true;
            }

            if (!compatible) {
                diag.printError(getLocation(), "Incompatible argument type for parameter " + (i + 1));
            }
        }

        setType(ft.getReturnType());
        return ft.getReturnType();
    }

    @Override
    public boolean isLValue() {
        return false;
    }

    @Override
    public void generateCode(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        List<GPRegister> activeTempRegisters = ctx.getActiveTempRegisters();
        int spillCount = activeTempRegisters.size();

        if (spillCount > 0) {
            asm.emitInstruction(ImmediateInstruction.ADDI, GPRegister.SP, GPRegister.SP, -4 * spillCount);
            for (int i = 0; i < spillCount; i++) {
                asm.emitInstruction(MemoryInstruction.SW, activeTempRegisters.get(i), null, 4 * i, GPRegister.SP);
            }
        }

        // Evaluate arguments into a0-a7
        for (int i = 0; i < arguments.size() && i < 8; i++) {
            GPRegister argReg = GPRegister.values()[GPRegister.A0.ordinal() + i];
            arguments.get(i).generateCode(ctx, argReg);
        }

        // Emit call
        if (callee instanceof PrimaryExp) {
            String funcName = ((PrimaryExp) callee).getText();
            TextLabel funcLabel = ctx.getFunctionLabel(funcName);
            if (funcLabel == null) {
                throw new IllegalStateException("Function label not found: " + funcName);
            }
            asm.emitInstruction(JumpInstruction.JAL, funcLabel);
        } else {
            throw new UnsupportedOperationException("Indirect function calls not supported");
        }

        if (spillCount > 0) {
            for (int i = spillCount - 1; i >= 0; i--) {
                asm.emitInstruction(MemoryInstruction.LW, activeTempRegisters.get(i), null, 4 * i, GPRegister.SP);
            }
            asm.emitInstruction(ImmediateInstruction.ADDI, GPRegister.SP, GPRegister.SP, 4 * spillCount);
        }

        // Move result from A0 to target
        if (target != GPRegister.A0) {
            asm.emitInstruction(RegisterInstruction.ADD, target, GPRegister.A0, GPRegister.ZERO);
        }
    }
}