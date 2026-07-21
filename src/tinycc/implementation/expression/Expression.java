package tinycc.implementation.expression;

import tinycc.asmgen.GPRegister;
import tinycc.diagnostic.Diagnostic;
import tinycc.diagnostic.Locatable;
import tinycc.implementation.Scope;
import tinycc.implementation.type.BaseType;
import tinycc.implementation.type.Type;
import tinycc.implementation.CodeGenContext;

/**
 * The main expression class (see project description)
 *
 * You can change this class but the given name of the class must not be
 * modified.
 */
public abstract class Expression {

	private Type computedType;
    private Locatable location;

	/**
	 * Creates a string representation of this expression.
	 *
	 * @remarks See project documentation.
	 * @see StringBuilder
	 */
	@Override
	public abstract String toString();

	public abstract Type checkSemantics(Scope scope, Diagnostic diag);

    public abstract boolean isLValue();

    public Type getType() {
        return computedType;
    }

    protected void setType(Type type) {
        this.computedType = type;
    }

    public Locatable getLocation() {
        return location;
    }

    protected void setLocation(Locatable location) {
        this.location = location;
    }

    public Type getPromotedType() {
        if (computedType == null) {
            throw new IllegalStateException("Type not computed yet. Call checkSemantics first.");
        }
        if (computedType.isIntegerType() && !computedType.equals(new BaseType(BaseType.Kind.INT))) {
            return new BaseType(BaseType.Kind.INT);
        }
        return computedType;
    }

    public boolean isNullPointerConstant() {
        return false;
    }

    public abstract void generateCode(CodeGenContext ctx, GPRegister target);

}
