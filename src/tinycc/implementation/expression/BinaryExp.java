package tinycc.implementation.expression;

import tinycc.asmgen.AsmGen;
import tinycc.asmgen.BranchInstruction;
import tinycc.asmgen.GPRegister;
import tinycc.asmgen.ImmediateInstruction;
import tinycc.asmgen.MemoryInstruction;
import tinycc.asmgen.RegisterInstruction;
import tinycc.asmgen.TextLabel;
import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.Type;

public class BinaryExp extends Expression {
    private final String operator;
    private final Expression left;
    private final Expression right;

    public BinaryExp(String operator, Expression left, Expression right, Locatable loc) {
        if (operator == null || left == null || right == null || loc == null) {
            throw new IllegalArgumentException("Arguments cannot be null");
        }
        this.operator = operator;
        this.left = left;
        this.right = right;
        setLocation(loc);
    }

    public String getOperator() { return operator; }
    public Expression getLeft() { return left; }
    public Expression getRight() { return right; }

    @Override
    public String toString() {
        return "Binary_" + operator + "[" + left.toString() + ", " + right.toString() + "]";
    }

    @Override
    public Type checkSemantics(Scope scope, Diagnostic diag) {
        Type intType = new BaseType(BaseType.Kind.INT);
        Type leftType = left.checkSemantics(scope, diag);
        Type rightType = right.checkSemantics(scope, diag);

        Type promotedLeft = leftType;
        Type promotedRight = rightType;
        if (leftType.isIntegerType() && !leftType.equals(intType)) {
            promotedLeft = intType;
        }
        if (rightType.isIntegerType() && !rightType.equals(intType)) {
            promotedRight = intType;
        }

        switch (operator) {
            case "+":
                if (promotedLeft.isIntegerType() && promotedRight.isIntegerType()) {
                    setType(intType);
                    return intType;
                }
                if (promotedLeft.isPointerType() && promotedRight.isIntegerType()) {
                    if (!promotedLeft.getPointsTo().isComplete()) {
                        diag.printError(getLocation(), "Pointer arithmetic requires complete type");
                    }
                    setType(leftType);
                    return leftType;
                }
                if (promotedLeft.isIntegerType() && promotedRight.isPointerType()) {
                    if (!promotedRight.getPointsTo().isComplete()) {
                        diag.printError(getLocation(), "Pointer arithmetic requires complete type");
                    }
                    setType(rightType);
                    return rightType;
                }
                diag.printError(getLocation(), "Invalid operands for +");
                setType(intType);
                return intType;

            case "-":
                if (promotedLeft.isIntegerType() && promotedRight.isIntegerType()) {
                    setType(intType);
                    return intType;
                }
                if (promotedLeft.isPointerType() && promotedRight.isIntegerType()) {
                    if (!promotedLeft.getPointsTo().isComplete()) {
                        diag.printError(getLocation(), "Pointer arithmetic requires complete type");
                    }
                    setType(leftType);
                    return leftType;
                }
                if (promotedLeft.isPointerType() && promotedRight.isPointerType()) {
                    if (!promotedLeft.equals(promotedRight)) {
                        diag.printError(getLocation(), "Pointer subtraction requires identical types");
                    } else if (!promotedLeft.getPointsTo().isComplete()) {
                        diag.printError(getLocation(), "Pointer subtraction requires complete type");
                    }
                    setType(intType);
                    return intType;
                }
                diag.printError(getLocation(), "Invalid operands for -");
                setType(intType);
                return intType;

            case "*":
            case "/":
                if (promotedLeft.isIntegerType() && promotedRight.isIntegerType()) {
                    setType(intType);
                    return intType;
                }
                diag.printError(getLocation(), "Invalid operands for " + operator);
                setType(intType);
                return intType;

            case "==":
            case "!=":
                if (promotedLeft.isIntegerType() && promotedRight.isIntegerType()) {
                    setType(intType);
                    return intType;
                }
                if (promotedLeft.isPointerType() && promotedRight.isPointerType()) {
                    if (promotedLeft.equals(promotedRight) ||
                            promotedLeft.getPointsTo().isVoid() ||
                            promotedRight.getPointsTo().isVoid()) {
                        setType(intType);
                        return intType;
                    }
                    diag.printError(getLocation(), "Incompatible pointer types for comparison");
                    setType(intType);
                    return intType;
                }
                if (promotedLeft.isPointerType() && right.isNullPointerConstant()) {
                    setType(intType);
                    return intType;
                }
                if (left.isNullPointerConstant() && promotedRight.isPointerType()) {
                    setType(intType);
                    return intType;
                }
                diag.printError(getLocation(), "Invalid operands for " + operator);
                setType(intType);
                return intType;

            case "<":
            case ">":
            case "<=":
            case ">=":
                if (promotedLeft.isIntegerType() && promotedRight.isIntegerType()) {
                    setType(intType);
                    return intType;
                }
                if (promotedLeft.isPointerType() && promotedRight.isPointerType()) {
                    if (!promotedLeft.equals(promotedRight)) {
                        diag.printError(getLocation(), "Incompatible pointer types for comparison");
                    }
                    setType(intType);
                    return intType;
                }
                diag.printError(getLocation(), "Invalid operands for " + operator);
                setType(intType);
                return intType;

            case "=":
                if (!left.isLValue()) {
                    diag.printError(getLocation(), "Left side of assignment is not an lvalue");
                }
                boolean assignable = false;
                if (leftType.equals(rightType)) {
                    assignable = true;
                } else if (leftType.isIntegerType() && rightType.isIntegerType()) {
                    assignable = true;
                } else if (leftType.isPointerType() && rightType.isPointerType() &&
                        (leftType.getPointsTo().isVoid() || rightType.getPointsTo().isVoid())) {
                    assignable = true;
                } else if (leftType.isPointerType() && right.isNullPointerConstant()) {
                    assignable = true;
                }
                if (!assignable) {
                    diag.printError(getLocation(), "Incompatible types in assignment");
                }
                setType(leftType);
                return leftType;

            case "&&":
            case "||":
                if (!leftType.isScalar()) {
                    diag.printError(getLocation(), "Left operand of " + operator + " must be scalar");
                }
                if (!rightType.isScalar()) {
                    diag.printError(getLocation(), "Right operand of " + operator + " must be scalar");
                }
                setType(intType);
                return intType;

            default:
                diag.printError(getLocation(), "Unknown binary operator: " + operator);
                setType(intType);
                return intType;
        }
    }

    @Override
    public boolean isLValue() {
        return false;
    }

    @Override
    public void generateCode(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();

        if (operator.equals("&&")) {
            generateShortCircuitAnd(ctx, target);
            return;
        }
        if (operator.equals("||")) {
            generateShortCircuitOr(ctx, target);
            return;
        }
        if (operator.equals("=")) {
            generateAssignment(ctx, target);
            return;
        }

        left.generateCode(ctx, target);
        GPRegister rightReg = ctx.allocTemp();
        right.generateCode(ctx, rightReg);

        switch (operator) {
            case "+":
                if (left.getType().isPointerType() && right.getType().isIntegerType()) {
                    Type elemType = left.getType().getPointsTo();
                    int elemSize = elemType.getSize();
                    if (elemSize > 1) {
                        GPRegister scaleReg = ctx.allocTemp();
                        asm.emitInstruction(ImmediateInstruction.ADDI, scaleReg, GPRegister.ZERO, elemSize);
                        asm.emitInstruction(RegisterInstruction.MUL, rightReg, rightReg, scaleReg);
                        ctx.freeTemp();
                    }
                    asm.emitInstruction(RegisterInstruction.ADD, target, target, rightReg);
                } else if (left.getType().isIntegerType() && right.getType().isPointerType()) {
                    Type elemType = right.getType().getPointsTo();
                    int elemSize = elemType.getSize();
                    if (elemSize > 1) {
                        GPRegister scaleReg = ctx.allocTemp();
                        asm.emitInstruction(ImmediateInstruction.ADDI, scaleReg, GPRegister.ZERO, elemSize);
                        asm.emitInstruction(RegisterInstruction.MUL, target, target, scaleReg);
                        ctx.freeTemp();
                    }
                    asm.emitInstruction(RegisterInstruction.ADD, target, target, rightReg);
                } else {
                    asm.emitInstruction(RegisterInstruction.ADD, target, target, rightReg);
                }
                break;

            case "-":
                if (left.getType().isPointerType() && right.getType().isIntegerType()) {
                    Type elemType = left.getType().getPointsTo();
                    int elemSize = elemType.getSize();
                    if (elemSize > 1) {
                        GPRegister scaleReg = ctx.allocTemp();
                        asm.emitInstruction(ImmediateInstruction.ADDI, scaleReg, GPRegister.ZERO, elemSize);
                        asm.emitInstruction(RegisterInstruction.MUL, rightReg, rightReg, scaleReg);
                        ctx.freeTemp();
                    }
                    asm.emitInstruction(RegisterInstruction.SUB, target, target, rightReg);
                } else if (left.getType().isPointerType() && right.getType().isPointerType()) {
                    asm.emitInstruction(RegisterInstruction.SUB, target, target, rightReg);
                    Type elemType = left.getType().getPointsTo();
                    int elemSize = elemType.getSize();
                    if (elemSize > 1) {
                        GPRegister scaleReg = ctx.allocTemp();
                        asm.emitInstruction(ImmediateInstruction.ADDI, scaleReg, GPRegister.ZERO, elemSize);
                        asm.emitInstruction(RegisterInstruction.DIV, target, target, scaleReg);
                        ctx.freeTemp();
                    }
                } else {
                    asm.emitInstruction(RegisterInstruction.SUB, target, target, rightReg);
                }
                break;

            case "*":
                asm.emitInstruction(RegisterInstruction.MUL, target, target, rightReg);
                break;

            case "/":
                asm.emitInstruction(RegisterInstruction.DIV, target, target, rightReg);
                break;

            case "==":
                generateComparison(ctx, target, rightReg, true);
                break;

            case "!=":
                generateComparison(ctx, target, rightReg, false);
                break;

            case "<":
                generateRelational(ctx, target, rightReg, BranchInstruction.BLTZ);
                break;

            case ">":
                generateRelational(ctx, target, rightReg, BranchInstruction.BGTZ);
                break;

            case "<=":
                generateRelational(ctx, target, rightReg, BranchInstruction.BLEZ);
                break;

            case ">=":
                generateRelational(ctx, target, rightReg, BranchInstruction.BGEZ);
                break;

            default:
                throw new UnsupportedOperationException("Unknown binary operator: " + operator);
        }

        ctx.freeTemp();
    }

    private void generateAssignment(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        GPRegister rightReg = ctx.allocTemp();
        right.generateCode(ctx, rightReg);

        if (left instanceof PrimaryExp) {
            PrimaryExp var = (PrimaryExp) left;
            String name = var.getText();
            Type varType = var.getType();
            boolean isChar = varType.equals(new BaseType(BaseType.Kind.CHAR));
            if (ctx.hasLocal(name)) {
                int offset = ctx.getLocalOffset(name);
                if (isChar) {
                    asm.emitInstruction(MemoryInstruction.SB, rightReg, null, offset, GPRegister.S0);
                } else {
                    asm.emitInstruction(MemoryInstruction.SW, rightReg, null, offset, GPRegister.S0);
                }
            } else {
                GPRegister addrReg = ctx.allocTemp();
                asm.emitInstruction(MemoryInstruction.LA, addrReg, ctx.getGlobalLabel(name), GPRegister.ZERO);
                if (isChar) {
                    asm.emitInstruction(MemoryInstruction.SB, rightReg, null, 0, addrReg);
                } else {
                    asm.emitInstruction(MemoryInstruction.SW, rightReg, null, 0, addrReg);
                }
                ctx.freeTemp();
            }
        } else if (left instanceof UnaryExp && ((UnaryExp) left).getOperator().equals("*")) {
            GPRegister addrReg = ctx.allocTemp();
            ((UnaryExp) left).getExprOperand().generateCode(ctx, addrReg);
            Type pointedType = left.getType();
            if (pointedType.equals(new BaseType(BaseType.Kind.CHAR))) {
                asm.emitInstruction(MemoryInstruction.SB, rightReg, null, 0, addrReg);
            } else {
                asm.emitInstruction(MemoryInstruction.SW, rightReg, null, 0, addrReg);
            }
            ctx.freeTemp();
        } else {
            throw new UnsupportedOperationException("Assignment to non-lvalue");
        }

        asm.emitInstruction(RegisterInstruction.ADD, target, rightReg, GPRegister.ZERO);
        ctx.freeTemp();
    }

    private void generateComparison(CodeGenContext ctx, GPRegister leftReg, GPRegister rightReg, boolean isEqual) {
        AsmGen asm = ctx.getAsmGen();
        TextLabel trueLabel = asm.makeUniqueTextLabel("cmp_true");
        TextLabel endLabel = asm.makeUniqueTextLabel("cmp_end");

        if (isEqual) {
            asm.emitInstruction(BranchInstruction.BEQ, leftReg, rightReg, trueLabel);
        } else {
            asm.emitInstruction(BranchInstruction.BNE, leftReg, rightReg, trueLabel);
        }
        asm.emitInstruction(ImmediateInstruction.ADDI, leftReg, GPRegister.ZERO, 0);
        asm.emitInstruction(tinycc.asmgen.JumpInstruction.J, endLabel);
        asm.emitLabel(trueLabel);
        asm.emitInstruction(ImmediateInstruction.ADDI, leftReg, GPRegister.ZERO, 1);
        asm.emitLabel(endLabel);
    }

    private void generateRelational(CodeGenContext ctx, GPRegister leftReg, GPRegister rightReg, BranchInstruction branchInsn) {
        AsmGen asm = ctx.getAsmGen();
        TextLabel trueLabel = asm.makeUniqueTextLabel("cmp_true");
        TextLabel endLabel = asm.makeUniqueTextLabel("cmp_end");

        GPRegister diffReg = ctx.allocTemp();
        asm.emitInstruction(RegisterInstruction.SUB, diffReg, leftReg, rightReg);
        asm.emitInstruction(branchInsn, diffReg, trueLabel);
        ctx.freeTemp();

        asm.emitInstruction(ImmediateInstruction.ADDI, leftReg, GPRegister.ZERO, 0);
        asm.emitInstruction(tinycc.asmgen.JumpInstruction.J, endLabel);
        asm.emitLabel(trueLabel);
        asm.emitInstruction(ImmediateInstruction.ADDI, leftReg, GPRegister.ZERO, 1);
        asm.emitLabel(endLabel);
    }

    private void generateShortCircuitAnd(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        TextLabel falseLabel = asm.makeUniqueTextLabel("and_false");
        TextLabel endLabel = asm.makeUniqueTextLabel("and_end");

        left.generateCode(ctx, target);
        asm.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, falseLabel);
        right.generateCode(ctx, target);
        asm.emitInstruction(BranchInstruction.BEQ, target, GPRegister.ZERO, falseLabel);
        asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, 1);
        asm.emitInstruction(tinycc.asmgen.JumpInstruction.J, endLabel);
        asm.emitLabel(falseLabel);
        asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, 0);
        asm.emitLabel(endLabel);
    }

    private void generateShortCircuitOr(CodeGenContext ctx, GPRegister target) {
        AsmGen asm = ctx.getAsmGen();
        TextLabel trueLabel = asm.makeUniqueTextLabel("or_true");
        TextLabel endLabel = asm.makeUniqueTextLabel("or_end");

        left.generateCode(ctx, target);
        asm.emitInstruction(BranchInstruction.BNE, target, GPRegister.ZERO, trueLabel);
        right.generateCode(ctx, target);
        asm.emitInstruction(BranchInstruction.BNE, target, GPRegister.ZERO, trueLabel);
        asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, 0);
        asm.emitInstruction(tinycc.asmgen.JumpInstruction.J, endLabel);
        asm.emitLabel(trueLabel);
        asm.emitInstruction(ImmediateInstruction.ADDI, target, GPRegister.ZERO, 1);
        asm.emitLabel(endLabel);
    }
}