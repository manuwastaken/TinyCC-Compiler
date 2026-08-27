package tinycc.parser;

import java.util.ArrayList;
import java.util.List;

import tinycc.diagnostic.Locatable;
import tinycc.implementation.ExternalDeclaration;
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
import tinycc.implementation.statement.EmptyStatement;
import tinycc.implementation.statement.ExpressionStatement;
import tinycc.implementation.statement.IfStatement;
import tinycc.implementation.statement.ReturnStatement;
import tinycc.implementation.statement.Statement;
import tinycc.implementation.statement.WhileStatement;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.PointerType;
import tinycc.implementation.type.Type;

public class ASTFactoryImpl implements ASTFactory {
    private final List<ExternalDeclaration> externalDeclarations;

    public ASTFactoryImpl() {
        this.externalDeclarations = new ArrayList<>();
    }

    public List<ExternalDeclaration> getExternalDeclarations() {
        return this.externalDeclarations;
    }

    @Override
    public Statement createBlockStatement(final Locatable loc, final List<Statement> statements) {
        return new BlockStatement(statements == null ? new ArrayList<Statement>() : statements);
    }

    @Override
    public Statement createBreakStatement(final Locatable loc) {
        return new EmptyStatement();
    }

    @Override
    public Statement createContinueStatement(final Locatable loc) {
        return new EmptyStatement();
    }

    @Override
    public Statement createDeclarationStatement(final Type type, final Token name, final Expression init) {
        return new DeclarationStatement(type, name, init);
    }

    @Override
    public Statement createExpressionStatement(final Locatable loc, final Expression expression) {
        return new ExpressionStatement(expression);
    }

    @Override
    public Statement createIfStatement(final Locatable loc, final Expression condition, final Statement consequence,
            final Statement alternative) {
        return new IfStatement(condition, consequence, alternative);
    }

    @Override
    public Statement createReturnStatement(final Locatable loc, final Expression expression) {
        return new ReturnStatement(expression, loc);
    }

    @Override
    public Statement createWhileStatement(final Locatable loc, final Expression condition, final Statement body) {
        return new WhileStatement(condition, body);
    }

    @Override
    public Statement createAnnotatedWhileStatement(
            Locatable loc, Expression condition, Statement body,
            Expression invariant, Expression term, Token loopBound) {
        return new WhileStatement(condition, body, invariant, term, loopBound);
    }

    @Override
    public Statement createAssumeStatement(final Locatable loc, final Expression condition) {
        return new AssumeStatement(condition);
    }

    @Override
    public Statement createAssertStatement(final Locatable loc, final Expression condition) {
        return new AssertStatement(condition);
    }

    @Override
    public Type createFunctionType(final Type returnType, final List<Type> parameters) {
        return new FunctionType(returnType, parameters == null ? new ArrayList<Type>() : parameters);
    }

    @Override
    public Type createPointerType(final Type pointsTo) {
        return new PointerType(pointsTo);
    }

    @Override
    public Type createBaseType(final TokenKind kind) {
        if (kind == TokenKind.CHAR) {
            return new BaseType(BaseType.Kind.CHAR);
        }
        if (kind == TokenKind.INT) {
            return new BaseType(BaseType.Kind.INT);
        }
        if (kind == TokenKind.VOID) {
            return new BaseType(BaseType.Kind.VOID);
        }
        throw new IllegalArgumentException("Unsupported base type: " + kind);
    }

    @Override
    public Expression createBinaryExpression(final Token operator, final Expression left, final Expression right) {
        return new BinaryExp(operator.getText(), left, right, operator);
    }

    @Override
    public Expression createCallExpression(final Token token, final Expression callee,
            final List<Expression> arguments) {
        return new CallExp(callee, arguments == null ? new ArrayList<Expression>() : arguments, token);
    }

    @Override
    public Expression createConditionalExpression(final Token token, final Expression condition,
            final Expression consequence, final Expression alternative) {
        return new ConditionalExp(condition, consequence, alternative, token);
    }

    @Override
    public Expression createUnaryExpression(final Token operator, final boolean postfix, final Expression operand) {
        return new UnaryExp(operator.getText(), operand, operator);
    }

    @Override
    public Expression createPrimaryExpression(final Token token) {
        if (token == null) {
            throw new IllegalArgumentException("Token cannot be null");
        }
        if (token.getKind() == TokenKind.IDENTIFIER) {
            return new PrimaryExp(PrimaryExp.Kind.VAR, token);
        }
        if (token.getKind() == TokenKind.NUMBER) {
            return new PrimaryExp(PrimaryExp.Kind.INT_CONST, token);
        }
        if (token.getKind() == TokenKind.CHARACTER) {
            return new PrimaryExp(PrimaryExp.Kind.CHAR_CONST, token);
        }
        if (token.getKind() == TokenKind.STRING) {
            return new PrimaryExp(PrimaryExp.Kind.STRING_CONST, token);
        }
        throw new IllegalArgumentException("Unsupported primary token: " + token.getKind());
    }

    @Override
    public void createExternalDeclaration(final Type type, final Token name) {
        this.externalDeclarations.add(new ExternalDeclaration(type, name, null, null));
    }

    @Override
    public void createFunctionDefinition(final Type type, final Token name, final List<Token> parameterNames,
            final Statement body) {
        this.externalDeclarations.add(new ExternalDeclaration(type, name, parameterNames, body));
    }
}