package tinycc.implementation.statement;

import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.CodeGenContext;
import tinycc.implementation.Scope;
import tinycc.implementation.type.Type;

/**
 * The main statement class (see project description)
 *
 * You can change this class but the given name of the class must not be
 * modified.
 */
public abstract class Statement {

	/**
	 * Creates a string representation of this statement.
	 *
	 * @remarks See project documentation.
	 * @see StringBuilder
	 */
	@Override
	public abstract String toString();

	public abstract void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag);

	public abstract void generateCode(CodeGenContext ctx);
}
