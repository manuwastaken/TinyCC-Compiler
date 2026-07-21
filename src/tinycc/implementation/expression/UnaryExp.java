package tinycc.implementation.expression;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.ImmediateInstruction;
import tinycc.asmgen.MemoryInstruction;
import tinycc.asmgen.RegisterInstruction;
import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.PointerType;
import tinycc.implementation.type.Type;

public class UnaryExp extends Expression {
    private final String operator;
    private final Expression exprOperand;
    private final Type typeOperand;

    public UnaryExp(String operator, Expression operand, Locatable loc) {
        if (operator == null || operand == null || loc == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.operator = operator;
        this.exprOperand = operand;
        this.typeOperand = null;
        setLocation(loc);
    }

    public UnaryExp(String operator, Type typeOperand, Locatable loc) {
        if (operator == null || typeOperand == null || loc == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.operator = operator;
        this.exprOperand = null;
        this.typeOperand = typeOperand;
        setLocation(loc);
    }

    public String getOperator() { return operator; }
    public Expression getExprOperand() { return exprOperand; }
    public Type getTypeOperand() { return typeOperand; }

    @Override
    public String toString() {
        String operandStr = (exprOperand != null) ? exprOperand.toString() : typeOperand.toString();
        return "Unary_" + operator + "[" + operandStr + "]";
    }

    @Override
    public Type checkSemantics(Scope scope, Diagnostic diag) {
        Type intType = new BaseType(BaseType.Kind.INT);
        switch (operator) {
            case "*":
                Type ptrType = exprOperand.checkSemantics(scope, diag);
                if (!ptrType.isPointerType()) {
                    diag.printError(getLocation(), "Cannot dereference non-pointer type");
                    setType(intType);
                    return intType;
                }
                Type pointsTo = ptrType.getPointsTo();
                if (!pointsTo.isComplete()) {
                    diag.printError(getLocation(), "Cannot dereference pointer to incomplete type");
                    setType(intType);
                    return intType;
                }
                setType(pointsTo);
                return pointsTo;

            case "&":
                Type operandType = exprOperand.checkSemantics(scope, diag);
                if (!exprOperand.isLValue()) {
                    diag.printError(getLocation(), "Cannot take address of non-lvalue");
                }
                if (!operandType.isComplete()) {
                    diag.printError(getLocation(), "Cannot take address of incomplete type");
                }
                Type addrType = new PointerType(operandType);
                setType(addrType);
                return addrType;

            case "-":
                Type minusType = exprOperand.checkSemantics(scope, diag);
                if (!minusType.isIntegerType()) {
                    diag.printError(getLocation(), "Unary minus requires integer operand");
                }
                setType(intType);
                return intType;

            case "!":
                Type notType = exprOperand.checkSemantics(scope, diag);
                if (!notType.isScalar()) {
                    diag.printError(getLocation(), "Logical not requires scalar operand");
                }
                setType(intType);
                return intType;

            case "sizeof":
                if (exprOperand != null) {
                    Type sizeofExprType = exprOperand.checkSemantics(scope, diag);
                    if (!sizeofExprType.isComplete()) {
                        diag.printError(getLocation(), "sizeof requires complete type");
                    }
                } else {
                    if (!typeOperand.isComplete()) {
                        diag.printError(getLocation(), "sizeof requires complete type");
                    }
                }
                setType(intType);
                return intType;

            default:
                diag.printError(getLocation(), "Unknown unary operator: " + operator);
                setType(intType);
                return intType;
        }
    }

    @Override
    public boolean isLValue() {
        return operator.equals("*");
    }

    @Override
    public void generateCode(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        switch (operator) {
            case "*":
                exprOperand.generateCode(ctx, target);
                Type pointedType = getType();
                if (pointedType.equals(new BaseType(BaseType.Kind.CHAR))) {
                    asm.emitInstruction(MemoryInstruction.LBU, target, null, 0, target);
                } else {
                    asm.emitInstruction(MemoryInstruction.LW, target, null, 0, target);
                }
                break;

            case "&":
                if (exprOperand instanceof PrimaryExp) {
                    PrimaryExp var = (PrimaryExp) exprOperand;
                    String name = var.getText();
                    if (ctx.hasLocal(name)) {
                        int offset = ctx.getLocalOffset(name);
                        asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.S0, offset);
                    } else {
                        asm.emitInstruction(MemoryInstruction.LA, target, ctx.getGlobalLabel(name), GPRegister.ZERO);
                    }
                } else if (exprOperand instanceof UnaryExp && ((UnaryExp) exprOperand).getOperator().equals("*")) {
                    ((UnaryExp) exprOperand).getExprOperand().generateCode(ctx, target);
                } else {
                    throw new UnsupportedOperationException("Cannot take address of this expression");
                }
                break;

            case "-":
                exprOperand.generateCode(ctx, target);
                asm.emitInstruction(RegisterInstruction.SUB, target, GPRegister.ZERO, target);
                break;

            case "!":
                exprOperand.generateCode(ctx, target);
                asm.emitInstruction(ImmediateInstruction.SLTIU, target, target, 1);
                break;

            case "sizeof":
                int size;
                if (exprOperand != null) {
                    Type t = exprOperand.getType();
                    size = (t != null) ? t.getSize() : 4;
                } else {
                    size = typeOperand.getSize();
                }
                asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, size);
                break;

            default:
                throw new UnsupportedOperationException("Unknown unary operator: " + operator);
        }
    }
}