package tinycc.implementation.type;

public class PointerType extends Type{
    private final Type pointsTo;

    public PointerType(Type pointsTo) {
        if (pointsTo == null) {
            throw new IllegalArgumentException("Pointer target type cannot be null");
        }
        this.pointsTo = pointsTo;
    }

    @Override
    public String toString() {
        return "Pointer[" + pointsTo.toString() + "]";
    }
}
