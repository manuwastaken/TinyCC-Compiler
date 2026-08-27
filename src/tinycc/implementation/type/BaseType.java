package tinycc.implementation.type;

public class BaseType extends Type {
    public enum Kind { CHAR, INT, VOID }

    private final Kind kind;

    public BaseType(Kind kind) {
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public String toString() {
        switch (kind) {
            case CHAR: return "Type_char";
            case INT: return "Type_int";
            case VOID: return "Type_void";
            default: throw new IllegalStateException();
        }
    }
}