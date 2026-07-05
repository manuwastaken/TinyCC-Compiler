package tinycc.implementation.type;


public class BaseType extends Type {
    
    public enum Kind {CHAR, INT, VOID}

    private final Kind kind;

    public BaseType(Kind kind) {
        this.kind = kind;
    }

    public Kind getKind() {
        return this.kind;
    }
    
    @Override
    public String toString() {
        if (kind ==  Kind.CHAR) {
            return "Type_char";
        }
        else if (kind == Kind.INT) {
            return "Type_int";
        }
        else if (kind == Kind.VOID) {
            return "Type_void";
        } else {
            throw new IllegalArgumentException("not a valid kind");
        }
    }
}
