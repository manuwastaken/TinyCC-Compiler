package tinycc.implementation.type;

/**
 * The main type class (see project description)
 *
 * You can change this class but the given name of the class must not be
 * modified.
 */
public abstract class Type {

	/**
	 * Creates a string representation of this type.
	 *
	 * @remarks See project documentation.
	 * @see StringBuilder
	 */
	@Override
	public abstract String toString();

	@Override
	public abstract boolean equals(Object obj);

	@Override
	public abstract int hashCode();

	/**
	 * Returns true if this type is an integer type (char or int).
	 */
	public abstract boolean isIntegerType();
	
	/**
	 * Returns true if this type is a pointer type.
	 */
	public abstract boolean isPointerType();

	/**
	 * Returns true if this type is complete (not void, not function type).
	 * Note: void* is complete because it is a pointer type.
	 */
	public abstract boolean isComplete();

	/**
	 * Returns true if this type is a scalar type (integer or pointer).
	 */
	public abstract boolean isScalar();

	/**
	 * Returns true if this type is void (the base type void, not void*).
	 */
	public abstract boolean isVoid();

	/**
	 * Returns true if this type is a function type.
	 */
	public abstract boolean isFunctionType();

	/**
	 * Returns the size in bytes for this type.
	 * char = 1, int = 4, pointer = 4.
	 * Function types and void have no size.
	 */
	public abstract int getSize();

	/**
	 * For pointer types, returns the type it points to.
	 * Throws for non-pointer types.
	 */
	public Type getPointsTo() {
		throw new UnsupportedOperationException("Not a pointer type: " + this);
	}

	/**
	 * For function types, returns the return type.
	 * Throws for non-function types.
	 */
	public Type getReturnType() {
		throw new UnsupportedOperationException("Not a function type: " + this);
	}

	/**
	 * For function types, returns the parameter types.
	 * Throws for non-function types.
	 */
	public java.util.List<Type> getParameterTypes() {
		throw new UnsupportedOperationException("Not a function type: " + this);
	}

}
