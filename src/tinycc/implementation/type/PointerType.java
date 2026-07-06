package tinycc.implementation.type;

import java.util.Objects;

public class PointerType extends Type {
    private final Type pointsTo;

    public PointerType(Type pointsTo) {
        if (pointsTo == null) {
            throw new IllegalArgumentException("Pointer target type cannot be null");
        }
        this.pointsTo = pointsTo;
    }

    @Override
    public Type getPointsTo() {
        return pointsTo;
    }

    @Override
    public String toString() {
        return "Pointer[" + pointsTo.toString() + "]";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PointerType)) return false;
        PointerType other = (PointerType) obj;
        return this.pointsTo.equals(other.pointsTo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pointsTo);
    }

    @Override
    public boolean isIntegerType() { return false; }

    @Override
    public boolean isPointerType() { return true; }

    @Override
    public boolean isComplete() { return true; }

    @Override
    public boolean isScalar() { return true; }

    @Override
    public boolean isVoid() { return false; }

    @Override
    public boolean isFunctionType() { return false; }

    @Override
    public int getSize() { return 4; }
}