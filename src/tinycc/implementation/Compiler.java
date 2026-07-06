package tinycc.implementation;

import java.util.List;

import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.statement.BlockStatement;
import tinycc.implementation.statement.Statement;
import tinycc.implementation.type.FunctionType;
import tinycc.implementation.type.Type;
import tinycc.parser.ASTFactory;
import tinycc.parser.ASTFactoryImpl;
import tinycc.parser.Lexer;
import tinycc.parser.Parser;
import tinycc.parser.Token;
import tinycc.logic.Formula;
import tinycc.asmgen.AsmGen;

/**
 * The main compiler class.
 *
 * An instance of this class will handle a single translation unit (e.g. input
 * file). There will be multiple instances of your class during runtime of your
 * compiler. You can change this class but the given name and signature of
 * methods and the name of the class must not be modified.
 */
public class Compiler {

	Diagnostic diagnostic;
	private ASTFactoryImpl astFactory;
    private List<ExternalDeclaration> externalDeclarations;

	/**
	 * Initializes the compiler class with the given diagnostic module
	 *
	 * @param diagnostic The diagnostic module to use
	 * @see Diagnostic
	 */
	public Compiler(final Diagnostic diagnostic) {
		this.diagnostic = diagnostic;
	}

	/**
	 * Returns the current ASTFactory which is used internally.
	 *
	 * @return The current ASTFactory which is used internally.
	 * @see ASTFactory
	 */
	public ASTFactory getASTFactory() {
		this.astFactory = new ASTFactoryImpl();
        return this.astFactory;
	}
	

	/**
	 * Parses a single translation unit which is given by an instance of the Lexer
	 * class.
	 *
	 * @param lexer The lexer to use
	 * @see Lexer
	 * @remarks This function is invoked only once in each instance of the compiler
	 *          class.
	 */
	public void parseTranslationUnit(final Lexer lexer) {
		Parser parser = new Parser(diagnostic, lexer, this.getASTFactory());
		parser.parseTranslationUnit();
		this.externalDeclarations = astFactory.getExternalDeclarations();
	}

	/**
	 * Checks the semantics of the input program.
	 *
	 * @see ASTFactory
	 * @remarks Use the diagnostics module to report errors. This function is
	 *          invoked only once in each instance of the compiler class.
	 */
	public void checkSemantics() {
		 if (externalDeclarations == null) {
            throw new IllegalStateException("parseTranslationUnit must be called before checkSemantics");
        }

        Scope globalScope = new Scope(null);

        for (ExternalDeclaration ed : externalDeclarations) {
            String name = ed.getName().getText();
            Type type = ed.getType();
            Token nameToken = ed.getName();

            if (type.isFunctionType()) {
                boolean isDefinition = ed.getBody() != null;
                DeclarationInfo existing = globalScope.lookupLocal(name);

                if (existing != null) {
                    if (!existing.getType().equals(type)) {
                        diagnostic.printError(nameToken, "Redeclaration of function '" + name + "' with different type");
                        continue;
                    }
                    if (isDefinition && existing.isDefinition()) {
                        diagnostic.printError(nameToken, "Redefinition of function '" + name + "'");
                        continue;
                    }
                    if (isDefinition && !existing.isDefinition()) {
                        globalScope.put(name, new DeclarationInfo(name, type, nameToken, true, true, false));
                    }
                } else {
                    globalScope.put(name, new DeclarationInfo(name, type, nameToken, true, isDefinition, false));
                }

                if (isDefinition) {
                    FunctionType ft = (FunctionType) type;
                    List<Type> paramTypes = ft.getParameterTypes();
                    List<Token> paramNames = ed.getParameterNames();

                    Scope functionScope = new Scope(globalScope);

                    if (paramNames != null) {
                        for (int i = 0; i < paramTypes.size(); i++) {
                            Type paramType = paramTypes.get(i);
                            if (paramType.isVoid()) {
                                diagnostic.printError(nameToken, "Function parameter cannot have void type");
                            }
                            if (i < paramNames.size() && paramNames.get(i) != null) {
                                Token paramName = paramNames.get(i);
                                DeclarationInfo paramDecl = new DeclarationInfo(
                                    paramName.getText(), paramType, paramName, false, false, true);
                                if (!functionScope.declare(paramName.getText(), paramDecl)) {
                                    diagnostic.printError(paramName, "Duplicate parameter name '" + paramName.getText() + "'");
                                }
                            }
                        }
                    }

                    Statement body = ed.getBody();
                    if (body instanceof BlockStatement) {
                        for (Statement stmt : ((BlockStatement) body).getStatements()) {
                            stmt.checkSemantics(functionScope, type, diagnostic);
                        }
                    } else if (body != null) {
                        body.checkSemantics(functionScope, type, diagnostic);
                    }
                }
            } else {
                DeclarationInfo existing = globalScope.lookupLocal(name);
                if (existing != null) {
                    if (!existing.getType().equals(type)) {
                        diagnostic.printError(nameToken, "Redeclaration of variable '" + name + "' with different type");
                    }
                } else {
                    globalScope.put(name, new DeclarationInfo(name, type, nameToken, false, true, false));
                }
            }
        }
    }

	/**
	 * Performs optimizations on the input program.
	 *
	 * @remarks Bonus exercise.
	 */
	public void performOptimizations() {
		throw new UnsupportedOperationException("TODO: implement this");
	}

	/**
	 * Generates code for the input program.
	 *
	 * @param out The target output stream.
	 * @remarks This function is invoked only once in each instance of the compiler
	 *          class. Only necessary if mentioned in the project description.
	 */
	public void generateCode(final AsmGen out) {
		throw new UnsupportedOperationException("TODO: implement this");
	}

	/**
	 * Generates verification conditions for the input program.
	 *
	 * @remarks This function is invoked only once in each instance of the compiler
	 *          class. Only necessary if mentioned in the project description.
	 */
	public Formula genVerificationConditions() {
		throw new UnsupportedOperationException("TODO: implement this");
	}
}
