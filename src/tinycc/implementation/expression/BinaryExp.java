package tinycc.implementation.expression;

import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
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
}