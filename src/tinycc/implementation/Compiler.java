package tinycc.implementation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.expression.BinaryExp;
import tinycc.implementation.expression.CallExp;
import tinycc.implementation.expression.ConditionalExp;
import tinycc.implementation.expression.Expression;
import tinycc.implementation.expression.PrimaryExp;
import tinycc.implementation.expression.UnaryExp;
import tinycc.implementation.statement.AssertStatement;
import tinycc.implementation.statement.AssumeStatement;
import tinycc.implementation.statement.BlockStatement;
import tinycc.implementation.statement.DeclarationStatement;
import tinycc.implementation.statement.ExpressionStatement;
import tinycc.implementation.statement.IfStatement;
import tinycc.implementation.statement.ReturnStatement;
import tinycc.implementation.statement.Statement;
import tinycc.implementation.statement.WhileStatement;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.PointerType;
import tinycc.implementation.type.Type;
import tinycc.logic.BinaryOpFormula;
import tinycc.logic.BinaryOperator;
import tinycc.logic.BoolConst;
import tinycc.logic.Formula;
import tinycc.logic.IntConst;
import tinycc.logic.UnaryOpFormula;
import tinycc.logic.UnaryOperator;
import tinycc.logic.Variable;
import tinycc.parser.ASTFactory;
import tinycc.parser.ASTFactoryImpl;
import tinycc.parser.Lexer;
import tinycc.parser.Parser;
import tinycc.parser.Token;

public class Compiler {
    private final Diagnostic diagnostic;
    private ASTFactoryImpl factory;
    private List<ExternalDeclaration> externalDeclarations;
    private final Map<String, DeclarationInfo> globalDeclarations;
    private Scope currentScope;

    public Compiler(Diagnostic diagnostic) {
        this.diagnostic = diagnostic;
        this.globalDeclarations = new HashMap<>();
    }

    public ASTFactory getAstFactory() {
        if (factory == null) {
            factory = new ASTFactoryImpl();
        }
        return factory;
    }

    public ASTFactory getASTFactory() {
        return getAstFactory();
    }

    public void parseTranslationUnit(Lexer lexer) {
        Parser parser = new Parser(diagnostic, lexer, getAstFactory());
        parser.parseTranslationUnit();
        externalDeclarations = factory.getExternalDeclarations();
    }

    public void checkSemantics() {
        for (ExternalDeclaration ext : externalDeclarations) {
            String name = ext.getName().getText();
            Type type = ext.getType();

            if (ext.isGlobalVariable()) {
                if (type.isVoid()) {
                    diagnostic.printError(ext.getName(), "variable cannot be void");
                    return;
                }
                if (globalDeclarations.containsKey(name)) {
                    DeclarationInfo existing = globalDeclarations.get(name);
                    if (!existing.getType().equals(type)) {
                        diagnostic.printError(ext.getName(), "redeclaration with different type");
                        return;
                    }
                } else {
                    globalDeclarations.put(name, new DeclarationInfo(type, ext.getName(), false));
                }
            } else if (ext.isFunctionDeclaration()) {
                if (globalDeclarations.containsKey(name)) {
                    DeclarationInfo existing = globalDeclarations.get(name);
                    if (!existing.getType().equals(type)) {
                        diagnostic.printError(ext.getName(), "redeclaration with different signature");
                        return;
                    }
                } else {
                    globalDeclarations.put(name, new DeclarationInfo(type, ext.getName(), false));
                }
            } else if (ext.isFunctionDefinition()) {
                if (globalDeclarations.containsKey(name)) {
                    DeclarationInfo existing = globalDeclarations.get(name);
                    if (!existing.getType().equals(type)) {
                        diagnostic.printError(ext.getName(), "redefinition with different signature");
                        return;
                    }
                    if (existing.isDefinition()) {
                        diagnostic.printError(ext.getName(), "function already defined");
                        return;
                    }
                    globalDeclarations.put(name, new DeclarationInfo(type, ext.getName(), true));
                } else {
                    globalDeclarations.put(name, new DeclarationInfo(type, ext.getName(), true));
                }
            }
        }

        for (ExternalDeclaration ext : externalDeclarations) {
            if (ext.isFunctionDefinition()) {
                currentScope = new Scope(true);
                FunctionType ft = (FunctionType) ext.getType();
                List<Type> paramTypes = ft.getParameters();
                List<Token> paramNames = ext.getParameterNames();

                for (int i = 0; i < paramTypes.size(); i++) {
                    if (paramTypes.get(i).isVoid()) {
                        diagnostic.printError(ext.getName(), "parameter cannot be void");
                        return;
                    }
                    if (paramNames.get(i) != null) {
                        currentScope.declare(paramNames.get(i).getText(), paramTypes.get(i));
                    }
                }

                checkStatement(ext.getBody(), ft.getReturnType());
            }
        }
    }

    private void checkStatement(Statement stmt, Type returnType) {
        if (stmt instanceof BlockStatement) {
            BlockStatement block = (BlockStatement) stmt;
            Scope oldScope = currentScope;
            currentScope = new Scope(currentScope);
            for (Statement s : block.getStatements()) {
                checkStatement(s, returnType);
            }
            currentScope = oldScope;
        } else if (stmt instanceof DeclarationStatement) {
            DeclarationStatement decl = (DeclarationStatement) stmt;
            if (decl.getType().isVoid()) {
                diagnostic.printError(decl.getName(), "variable cannot be void");
                return;
            }
            if (currentScope.isDeclaredLocally(decl.getName().getText())) {
                diagnostic.printError(decl.getName(), "variable already declared in this scope");
                return;
            }
            if (decl.getInit() != null) {
                Type initType = checkExpression(decl.getInit());
                if (!isAssignable(decl.getType(), initType)) {
                    diagnostic.printError(decl.getName(), "invalid initialization");
                    return;
                }
            }
            currentScope.declare(decl.getName().getText(), decl.getType());
        } else if (stmt instanceof ExpressionStatement) {
            checkExpression(((ExpressionStatement) stmt).getExpression());
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            Type condType = checkExpression(ifStmt.getCondition());
            if (!condType.isScalar()) {
                diagnostic.printError(ifStmt.getCondition().getLocatable(), "condition must be scalar");
                return;
            }
            checkStatement(ifStmt.getConsequence(), returnType);
            if (ifStmt.getAlternative() != null) {
                checkStatement(ifStmt.getAlternative(), returnType);
            }
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            Type condType = checkExpression(whileStmt.getCondition());
            if (!condType.isScalar()) {
                diagnostic.printError(whileStmt.getCondition().getLocatable(), "condition must be scalar");
                return;
            }
            checkStatement(whileStmt.getBody(), returnType);
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement ret = (ReturnStatement) stmt;
            if (ret.getExpression() != null) {
                Type exprType = checkExpression(ret.getExpression());
                if (!isAssignable(returnType, exprType)) {
                    diagnostic.printError(ret.getLocatable(), "invalid return type");
                    return;
                }
            } else if (!returnType.isVoid()) {
                diagnostic.printError(ret.getLocatable(), "return value required");
                return;
            }
        } else if (stmt instanceof AssertStatement) {
            checkExpression(((AssertStatement) stmt).getCondition());
        } else if (stmt instanceof AssumeStatement) {
            checkExpression(((AssumeStatement) stmt).getCondition());
        }
    }

    private Type promote(Type t) {
        if (t instanceof BaseType && ((BaseType) t).getKind() == BaseType.Kind.CHAR) {
            return new BaseType(BaseType.Kind.INT);
        }
        return t;
    }

    private Type checkExpression(Expression expr) {
        if (expr instanceof PrimaryExp) {
            PrimaryExp primary = (PrimaryExp) expr;
            if (primary.getKind() == PrimaryExp.Kind.VAR) {
                Type t = lookupVariable(primary.getName());
                if (t == null) {
                    diagnostic.printError(primary.getLocatable(), "undefined variable: " + primary.getName());
                    return new BaseType(BaseType.Kind.INT);
                }
                primary.setType(t);
                return t;
            } else if (primary.getKind() == PrimaryExp.Kind.INT_CONST || primary.getKind() == PrimaryExp.Kind.CHAR_CONST) {
                Type t = new BaseType(BaseType.Kind.INT);
                primary.setType(t);
                return t;
            } else if (primary.getKind() == PrimaryExp.Kind.STRING_CONST) {
                Type t = new PointerType(new BaseType(BaseType.Kind.CHAR));
                primary.setType(t);
                return t;
            }
        } else if (expr instanceof UnaryExp) {
            UnaryExp unary = (UnaryExp) expr;
            if (unary.getOperator().equals("sizeof")) {
                if (unary.getTypeOperand() != null) {
                    unary.setType(new BaseType(BaseType.Kind.INT));
                    return unary.getType();
                } else {
                    Type operandType = checkExpression(unary.getOperand());
                    unary.setType(new BaseType(BaseType.Kind.INT));
                    return unary.getType();
                }
            } else if (unary.getOperator().equals("&")) {
                Type operandType = checkExpression(unary.getOperand());
                if (!unary.getOperand().isLValue()) {
                    diagnostic.printError(unary.getLocatable(), "operand must be lvalue");
                    return new PointerType(operandType);
                }
                if (unary.getOperand() instanceof PrimaryExp && ((PrimaryExp) unary.getOperand()).getKind() == PrimaryExp.Kind.STRING_CONST) {
                    diagnostic.printError(unary.getLocatable(), "cannot take address of string literal");
                    return new PointerType(operandType);
                }
                Type t = new PointerType(operandType);
                unary.setType(t);
                return t;
            } else if (unary.getOperator().equals("*")) {
                Type operandType = checkExpression(unary.getOperand());
                if (!operandType.isPointer()) {
                    diagnostic.printError(unary.getLocatable(), "operand must be pointer");
                    return new BaseType(BaseType.Kind.INT);
                }
                Type t = ((PointerType) operandType).getPointsTo();
                unary.setType(t);
                return t;
            } else if (unary.getOperator().equals("!")) {
                Type operandType = checkExpression(unary.getOperand());
                if (!operandType.isScalar()) {
                    diagnostic.printError(unary.getLocatable(), "operand must be scalar");
                }
                Type t = new BaseType(BaseType.Kind.INT);
                unary.setType(t);
                return t;
            } else if (unary.getOperator().equals("-") || unary.getOperator().equals("+") || unary.getOperator().equals("~")) {
                Type operandType = checkExpression(unary.getOperand());
                if (!operandType.isInteger()) {
                    diagnostic.printError(unary.getLocatable(), "operand must be integer");
                }
                Type t = new BaseType(BaseType.Kind.INT);
                unary.setType(t);
                return t;
            }
        } else if (expr instanceof BinaryExp) {
            BinaryExp binary = (BinaryExp) expr;
            String op = binary.getOperator();
            Expression left = binary.getLeft();
            Expression right = binary.getRight();

            if (op.equals("=")) {
                Type leftType = checkExpression(left);
                Type rightType = checkExpression(right);
                if (!left.isLValue()) {
                    diagnostic.printError(binary.getLocatable(), "left side must be lvalue");
                    return leftType;
                }
                if (!isAssignable(leftType, rightType)) {
                    diagnostic.printError(binary.getLocatable(), "incompatible types in assignment");
                }
                binary.setType(leftType);
                return leftType;
            } else if (op.equals("+") || op.equals("-")) {
                Type leftType = checkExpression(left);
                Type rightType = checkExpression(right);
                if (leftType.isInteger() && rightType.isInteger()) {
                    binary.setType(new BaseType(BaseType.Kind.INT));
                } else if (op.equals("+") && leftType.isPointer() && rightType.isInteger()) {
                    if (!((PointerType) leftType).getPointsTo().isComplete()) {
                        diagnostic.printError(binary.getLocatable(), "pointer to incomplete type");
                    }
                    binary.setType(leftType);
                } else if (op.equals("+") && leftType.isInteger() && rightType.isPointer()) {
                    if (!((PointerType) rightType).getPointsTo().isComplete()) {
                        diagnostic.printError(binary.getLocatable(), "pointer to incomplete type");
                    }
                    binary.setType(rightType);
                } else if (op.equals("-") && leftType.isPointer() && rightType.isInteger()) {
                    if (!((PointerType) leftType).getPointsTo().isComplete()) {
                        diagnostic.printError(binary.getLocatable(), "pointer to incomplete type");
                    }
                    binary.setType(leftType);
                } else if (op.equals("-") && leftType.isPointer() && rightType.isPointer()) {
                    if (!leftType.equals(rightType)) {
                        diagnostic.printError(binary.getLocatable(), "incompatible pointer types");
                    }
                    if (!((PointerType) leftType).getPointsTo().isComplete()) {
                        diagnostic.printError(binary.getLocatable(), "pointer to incomplete type");
                    }
                    binary.setType(new BaseType(BaseType.Kind.INT));
                } else {
                    diagnostic.printError(binary.getLocatable(), "invalid operand types for " + op);
                    binary.setType(new BaseType(BaseType.Kind.INT));
                }
                return binary.getType();
            } else if (op.equals("*") || op.equals("/") || op.equals("%")) {
                Type leftType = checkExpression(left);
                Type rightType = checkExpression(right);
                if (!leftType.isInteger() || !rightType.isInteger()) {
                    diagnostic.printError(binary.getLocatable(), "operands must be integer");
                }
                binary.setType(new BaseType(BaseType.Kind.INT));
                return binary.getType();
            } else if (op.equals("==") || op.equals("!=")) {
                Type leftType = checkExpression(left);
                Type rightType = checkExpression(right);
                if (leftType.isInteger() && rightType.isInteger()) {
                } else if (leftType.isPointer() && rightType.isPointer()) {
                    if (!leftType.equals(rightType) && !isVoidPointer(leftType) && !isVoidPointer(rightType)) {
                        diagnostic.printError(binary.getLocatable(), "incompatible pointer types");
                    }
                } else if (leftType.isPointer() && isNullPointer(right)) {
                } else if (isNullPointer(left) && rightType.isPointer()) {
                } else {
                    diagnostic.printError(binary.getLocatable(), "invalid operand types for " + op);
                }
                binary.setType(new BaseType(BaseType.Kind.INT));
                return binary.getType();
            } else if (op.equals("<") || op.equals(">") || op.equals("<=") || op.equals(">=")) {
                Type leftType = checkExpression(left);
                Type rightType = checkExpression(right);
                if (leftType.isInteger() && rightType.isInteger()) {
                } else if (leftType.isPointer() && rightType.isPointer()) {
                    if (!leftType.equals(rightType)) {
                        diagnostic.printError(binary.getLocatable(), "incompatible pointer types");
                    }
                } else {
                    diagnostic.printError(binary.getLocatable(), "invalid operand types for " + op);
                }
                binary.setType(new BaseType(BaseType.Kind.INT));
                return binary.getType();
            } else if (op.equals("&&") || op.equals("||")) {
                Type leftType = checkExpression(left);
                Type rightType = checkExpression(right);
                if (!leftType.isScalar() || !rightType.isScalar()) {
                    diagnostic.printError(binary.getLocatable(), "operands must be scalar");
                }
                binary.setType(new BaseType(BaseType.Kind.INT));
                return binary.getType();
            }
        } else if (expr instanceof CallExp) {
            CallExp call = (CallExp) expr;
            Type calleeType = checkExpression(call.getCallee());
            if (!calleeType.isFunction()) {
                diagnostic.printError(call.getLocatable(), "called object is not a function");
                return new BaseType(BaseType.Kind.INT);
            }
            FunctionType ft = (FunctionType) calleeType;
            List<Type> paramTypes = ft.getParameters();
            List<Expression> args = call.getArguments();
            if (paramTypes.size() != args.size()) {
                diagnostic.printError(call.getLocatable(), "wrong number of arguments");
            } else {
                for (int i = 0; i < paramTypes.size(); i++) {
                    Type argType = checkExpression(args.get(i));
                    if (!isAssignable(paramTypes.get(i), argType)) {
                        diagnostic.printError(call.getLocatable(), "incompatible argument type");
                        break;
                    }
                }
            }
            call.setType(ft.getReturnType());
            return ft.getReturnType();
        } else if (expr instanceof ConditionalExp) {
            ConditionalExp cond = (ConditionalExp) expr;
            Type condType = checkExpression(cond.getCondition());
            if (!condType.isScalar()) {
                diagnostic.printError(cond.getCondition().getLocatable(), "condition must be scalar");
            }
            Type consType = checkExpression(cond.getConsequence());
            Type altType = checkExpression(cond.getAlternative());
            cond.setType(consType);
            return consType;
        }
        return new BaseType(BaseType.Kind.INT);
    }

    private Type lookupVariable(String name) {
        if (currentScope != null) {
            Type t = currentScope.lookup(name);
            if (t != null) return t;
        }
        if (globalDeclarations.containsKey(name)) {
            return globalDeclarations.get(name).getType();
        }
        return null;
    }

    private boolean isAssignable(Type left, Type right) {
        if (left.equals(right)) return true;
        if (left.isInteger() && right.isInteger()) return true;
        if (left.isPointer() && right.isPointer()) {
            if (isVoidPointer(left) || isVoidPointer(right)) return true;
            if (left.equals(right)) return true;
        }
        if (left.isPointer() && isNullConst(right)) return true;
        return false;
    }

    private boolean isVoidPointer(Type t) {
        return t instanceof PointerType && ((PointerType) t).getPointsTo().isVoid();
    }

    private boolean isNullPointer(Expression expr) {
        if (expr instanceof PrimaryExp && ((PrimaryExp) expr).getKind() == PrimaryExp.Kind.INT_CONST) {
            String text = ((PrimaryExp) expr).getToken().getText();
            try {
                return Integer.parseInt(text) == 0;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return false;
    }

    private boolean isNullConst(Type t) {
        return false;
    }

    // ==================== TASK 3: VERIFICATION CONDITIONS ====================

    private static class VCResult {
        final Formula pc;
        final Formula vc;
        VCResult(Formula pc, Formula vc) {
            this.pc = pc;
            this.vc = vc;
        }
    }

    public Formula genVerificationConditions() {
        ExternalDeclaration mainFunc = null;
        for (ExternalDeclaration ext : externalDeclarations) {
            if (ext.isFunctionDefinition()) {
                mainFunc = ext;
                break;
            }
        }
        if (mainFunc == null) {
            throw new RuntimeException("no function definition found");
        }
        VCResult result = computeVC(mainFunc.getBody(), BoolConst.TRUE);
        return new BinaryOpFormula(BinaryOperator.AND, result.pc, result.vc);
    }

    private VCResult computeVC(Statement stmt, Formula Q) {
        if (stmt instanceof BlockStatement) {
            BlockStatement block = (BlockStatement) stmt;
            Formula pc = Q;
            Formula vc = BoolConst.TRUE;
            List<Statement> stmts = block.getStatements();
            for (int i = stmts.size() - 1; i >= 0; i--) {
                VCResult r = computeVC(stmts.get(i), pc);
                pc = r.pc;
                vc = new BinaryOpFormula(BinaryOperator.AND, vc, r.vc);
            }
            return new VCResult(pc, vc);
        } else if (stmt instanceof AssumeStatement) {
            Formula cond = exprToFormula(((AssumeStatement) stmt).getCondition());
            return new VCResult(new BinaryOpFormula(BinaryOperator.IMPLIES, cond, Q), BoolConst.TRUE);
        } else if (stmt instanceof AssertStatement) {
            Formula cond = exprToFormula(((AssertStatement) stmt).getCondition());
            return new VCResult(new BinaryOpFormula(BinaryOperator.AND, cond, Q), BoolConst.TRUE);
        } else if (stmt instanceof ExpressionStatement) {
            Expression expr = ((ExpressionStatement) stmt).getExpression();
            return new VCResult(genVCExpr(expr, Q), BoolConst.TRUE);
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            Formula cond = exprToFormula(ifStmt.getCondition());
            VCResult thenR = computeVC(ifStmt.getConsequence(), Q);
            VCResult elseR = ifStmt.getAlternative() != null ? computeVC(ifStmt.getAlternative(), Q) : new VCResult(Q, BoolConst.TRUE);
            Formula pc = new BinaryOpFormula(BinaryOperator.AND,
                new BinaryOpFormula(BinaryOperator.IMPLIES, cond, thenR.pc),
                new BinaryOpFormula(BinaryOperator.IMPLIES, new UnaryOpFormula(UnaryOperator.NOT, cond), elseR.pc));
            Formula vc = new BinaryOpFormula(BinaryOperator.AND, thenR.vc, elseR.vc);
            return new VCResult(pc, vc);
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            Formula inv = exprToFormula(whileStmt.getInvariant());
            Formula cond = exprToFormula(whileStmt.getCondition());
            if (whileStmt.getTerm() != null) {
                Formula term = exprToFormula(whileStmt.getTerm());
                Variable k = new Variable("k", tinycc.logic.Type.INT);
                Formula zeroLeTerm = new BinaryOpFormula(BinaryOperator.LE, new IntConst(0), term);
                Formula termLeK1 = new BinaryOpFormula(BinaryOperator.LE, term,
                    new BinaryOpFormula(BinaryOperator.ADD, k, new IntConst(1)));
                Formula preCond = new BinaryOpFormula(BinaryOperator.AND, inv,
                    new BinaryOpFormula(BinaryOperator.AND, cond,
                        new BinaryOpFormula(BinaryOperator.AND, zeroLeTerm, termLeK1)));
                Formula postCond = new BinaryOpFormula(BinaryOperator.AND, inv,
                    new BinaryOpFormula(BinaryOperator.AND, zeroLeTerm,
                        new BinaryOpFormula(BinaryOperator.LE, term, k)));
                VCResult bodyR = computeVC(whileStmt.getBody(), postCond);
                Formula vc1 = new BinaryOpFormula(BinaryOperator.IMPLIES, preCond, bodyR.pc);
                Formula vc2 = new BinaryOpFormula(BinaryOperator.IMPLIES,
                    new BinaryOpFormula(BinaryOperator.AND, new UnaryOpFormula(UnaryOperator.NOT, cond), inv), Q);
                Formula vc = new BinaryOpFormula(BinaryOperator.AND, vc1,
                    new BinaryOpFormula(BinaryOperator.AND, vc2, bodyR.vc));
                Formula pc = new BinaryOpFormula(BinaryOperator.AND, inv, zeroLeTerm);
                return new VCResult(pc, vc);
            } else {
                VCResult bodyR = computeVC(whileStmt.getBody(), inv);
                Formula vc1 = new BinaryOpFormula(BinaryOperator.IMPLIES,
                    new BinaryOpFormula(BinaryOperator.AND, inv, cond), bodyR.pc);
                Formula vc2 = new BinaryOpFormula(BinaryOperator.IMPLIES,
                    new BinaryOpFormula(BinaryOperator.AND, new UnaryOpFormula(UnaryOperator.NOT, cond), inv), Q);
                Formula vc = new BinaryOpFormula(BinaryOperator.AND, vc1,
                    new BinaryOpFormula(BinaryOperator.AND, vc2, bodyR.vc));
                return new VCResult(inv, vc);
            }
        } else if (stmt instanceof ReturnStatement) {
            return new VCResult(BoolConst.TRUE, BoolConst.TRUE);
        } else if (stmt instanceof DeclarationStatement) {
            DeclarationStatement decl = (DeclarationStatement) stmt;
            if (decl.getInit() != null) {
                String varName = decl.getName().getText();
                Variable var = new Variable(varName, tinycc.logic.Type.INT);
                Formula rhs = exprToFormula(decl.getInit());
                return new VCResult(Q.subst(var, rhs), BoolConst.TRUE);
            }
            return new VCResult(Q, BoolConst.TRUE);
        }
        return new VCResult(Q, BoolConst.TRUE);
    }

    private Formula genVCExpr(Expression expr, Formula Q) {
        if (expr instanceof BinaryExp && ((BinaryExp) expr).getOperator().equals("=")) {
            BinaryExp assign = (BinaryExp) expr;
            if (assign.getLeft() instanceof PrimaryExp) {
                String varName = ((PrimaryExp) assign.getLeft()).getName();
                Variable var = new Variable(varName, tinycc.logic.Type.INT);
                Formula rhs = exprToFormula(assign.getRight());
                return Q.subst(var, rhs);
            }
        }
        return Q;
    }

    private Formula exprToFormula(Expression expr) {
        if (expr instanceof PrimaryExp) {
            PrimaryExp primary = (PrimaryExp) expr;
            if (primary.getKind() == PrimaryExp.Kind.VAR) {
                return new Variable(primary.getName(), tinycc.logic.Type.INT);
            } else if (primary.getKind() == PrimaryExp.Kind.INT_CONST) {
                return new IntConst(Integer.parseInt(primary.getToken().getText()));
            }
        } else if (expr instanceof BinaryExp) {
            BinaryExp binary = (BinaryExp) expr;
            String op = binary.getOperator();
            Formula left = exprToFormula(binary.getLeft());
            Formula right = exprToFormula(binary.getRight());
            switch (op) {
                case "+": return new BinaryOpFormula(BinaryOperator.ADD, left, right);
                case "-": return new BinaryOpFormula(BinaryOperator.SUB, left, right);
                case "*": return new BinaryOpFormula(BinaryOperator.MUL, left, right);
                case ">": return new BinaryOpFormula(BinaryOperator.GT, left, right);
                case "<": return new BinaryOpFormula(BinaryOperator.LT, left, right);
                case ">=": return new BinaryOpFormula(BinaryOperator.GE, left, right);
                case "<=": return new BinaryOpFormula(BinaryOperator.LE, left, right);
                case "==": return new BinaryOpFormula(BinaryOperator.EQ, left, right);
                case "!=": return new BinaryOpFormula(BinaryOperator.NE, left, right);
                case "&&": return new BinaryOpFormula(BinaryOperator.AND, intToBool(left), intToBool(right));
                case "||": return new BinaryOpFormula(BinaryOperator.OR, intToBool(left), intToBool(right));
            }
        } else if (expr instanceof UnaryExp) {
            UnaryExp unary = (UnaryExp) expr;
            if (unary.getOperator().equals("!")) {
                return new UnaryOpFormula(UnaryOperator.NOT, intToBool(exprToFormula(unary.getOperand())));
            }
        }
        throw new UnsupportedOperationException("unsupported expression in verification condition");
    }

    private Formula intToBool(Formula f) {
        if (f.getType() == tinycc.logic.Type.BOOL) return f;
        return new BinaryOpFormula(BinaryOperator.NE, f, new IntConst(0));
    }

    // ==================== TASK 4: OPTIMIZATIONS ====================

    public void performOptimizations() {
        for (int i = 0; i < externalDeclarations.size(); i++) {
            ExternalDeclaration ext = externalDeclarations.get(i);
            if (ext.isFunctionDefinition()) {
                Statement optimized = optimizeStatement(ext.getBody());
                externalDeclarations.set(i, new ExternalDeclaration(ext.getType(), ext.getName(), ext.getParameterNames(), optimized));
            }
        }
    }

    private Statement optimizeStatement(Statement stmt) {
        if (stmt instanceof BlockStatement) {
            BlockStatement block = (BlockStatement) stmt;
            List<Statement> optimized = new ArrayList<>();
            for (Statement s : block.getStatements()) {
                Statement opt = optimizeStatement(s);
                if (opt != null) optimized.add(opt);
            }
            return new BlockStatement(optimized);
        } else if (stmt instanceof IfStatement) {
            IfStatement ifStmt = (IfStatement) stmt;
            Expression optCond = optimizeExpression(ifStmt.getCondition());
            if (optCond instanceof PrimaryExp && ((PrimaryExp) optCond).getKind() == PrimaryExp.Kind.INT_CONST) {
                int val = Integer.parseInt(((PrimaryExp) optCond).getToken().getText());
                if (val != 0) {
                    return optimizeStatement(ifStmt.getConsequence());
                } else if (ifStmt.getAlternative() != null) {
                    return optimizeStatement(ifStmt.getAlternative());
                } else {
                    return null;
                }
            }
            return new IfStatement(optCond, optimizeStatement(ifStmt.getConsequence()),
                ifStmt.getAlternative() != null ? optimizeStatement(ifStmt.getAlternative()) : null);
        } else if (stmt instanceof WhileStatement) {
            WhileStatement whileStmt = (WhileStatement) stmt;
            Expression optCond = optimizeExpression(whileStmt.getCondition());
            if (optCond instanceof PrimaryExp && ((PrimaryExp) optCond).getKind() == PrimaryExp.Kind.INT_CONST) {
                int val = Integer.parseInt(((PrimaryExp) optCond).getToken().getText());
                if (val == 0) {
                    return null;
                }
            }
            return new WhileStatement(optCond, optimizeStatement(whileStmt.getBody()));
        } else if (stmt instanceof ExpressionStatement) {
            return new ExpressionStatement(optimizeExpression(((ExpressionStatement) stmt).getExpression()));
        } else if (stmt instanceof ReturnStatement) {
            ReturnStatement ret = (ReturnStatement) stmt;
            return new ReturnStatement(ret.getExpression() != null ? optimizeExpression(ret.getExpression()) : null, ret.getLocatable());
        }
        return stmt;
    }

    private Expression optimizeExpression(Expression expr) {
        if (expr instanceof BinaryExp) {
            BinaryExp binary = (BinaryExp) expr;
            Expression left = optimizeExpression(binary.getLeft());
            Expression right = optimizeExpression(binary.getRight());
            String op = binary.getOperator();

            if (left instanceof PrimaryExp && right instanceof PrimaryExp &&
                ((PrimaryExp) left).getKind() == PrimaryExp.Kind.INT_CONST &&
                ((PrimaryExp) right).getKind() == PrimaryExp.Kind.INT_CONST) {

                int l = Integer.parseInt(((PrimaryExp) left).getToken().getText());
                int r = Integer.parseInt(((PrimaryExp) right).getToken().getText());
                int res = 0;
                switch (op) {
                    case "+": res = l + r; break;
                    case "-": res = l - r; break;
                    case "*": res = l * r; break;
                    case "/": if (r != 0) res = l / r; break;
                    case "%": if (r != 0) res = l % r; break;
                    case "==": res = (l == r) ? 1 : 0; break;
                    case "!=": res = (l != r) ? 1 : 0; break;
                    case "<": res = (l < r) ? 1 : 0; break;
                    case ">": res = (l > r) ? 1 : 0; break;
                    case "<=": res = (l <= r) ? 1 : 0; break;
                    case ">=": res = (l >= r) ? 1 : 0; break;
                    case "&&": res = (l != 0 && r != 0) ? 1 : 0; break;
                    case "||": res = (l != 0 || r != 0) ? 1 : 0; break;
                }
                Token tok = new Token(new tinycc.diagnostic.Location("<optimized>", 0, 0), tinycc.parser.TokenKind.NUMBER, String.valueOf(res));
                return new PrimaryExp(PrimaryExp.Kind.INT_CONST, tok);
            }

            return new BinaryExp(op, left, right, (Token) binary.getLocatable());
        } else if (expr instanceof UnaryExp) {
            UnaryExp unary = (UnaryExp) expr;
            if (unary.getOperand() == null) {
                return expr;
            }
            Expression operand = optimizeExpression(unary.getOperand());
            if (unary.getOperator().equals("!") && operand instanceof PrimaryExp &&
                ((PrimaryExp) operand).getKind() == PrimaryExp.Kind.INT_CONST) {
                int val = Integer.parseInt(((PrimaryExp) operand).getToken().getText());
                int res = (val == 0) ? 1 : 0;
                Token tok = new Token(new tinycc.diagnostic.Location("<optimized>", 0, 0), tinycc.parser.TokenKind.NUMBER, String.valueOf(res));
                return new PrimaryExp(PrimaryExp.Kind.INT_CONST, tok);
            }
            return new UnaryExp(unary.getOperator(), operand, (Token) unary.getLocatable());
        } else if (expr instanceof CallExp) {
            CallExp call = (CallExp) expr;
            List<Expression> optArgs = new ArrayList<>();
            for (Expression arg : call.getArguments()) {
                optArgs.add(optimizeExpression(arg));
            }
            return new CallExp(optimizeExpression(call.getCallee()), optArgs, (Token) call.getLocatable());
        } else if (expr instanceof ConditionalExp) {
            ConditionalExp cond = (ConditionalExp) expr;
            Expression optCond = optimizeExpression(cond.getCondition());
            if (optCond instanceof PrimaryExp && ((PrimaryExp) optCond).getKind() == PrimaryExp.Kind.INT_CONST) {
                int val = Integer.parseInt(((PrimaryExp) optCond).getToken().getText());
                return val != 0 ? optimizeExpression(cond.getConsequence()) : optimizeExpression(cond.getAlternative());
            }
            return new ConditionalExp(optCond, optimizeExpression(cond.getConsequence()), optimizeExpression(cond.getAlternative()),
                (Token) cond.getLocatable());
        }
        return expr;
    }

    public void generateCode(tinycc.asmgen.AsmGen gen) {
        if (externalDeclarations == null) {
            throw new IllegalStateException("parseTranslationUnit must be called before generateCode");
        }
        new CodeGenerator(gen, externalDeclarations).generate();
    }
}