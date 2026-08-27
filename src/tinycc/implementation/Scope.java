package tinycc.implementation;

import java.util.HashMap;
import java.util.Map;
import tinycc.implementation.type.Type;

public class Scope {
    private final Scope parent;
    private final Map<String, Type> variables;
    private final boolean isGlobal;

    public Scope(boolean isGlobal) {
        this.parent = null;
        this.variables = new HashMap<>();
        this.isGlobal = isGlobal;
    }

    public Scope(Scope parent) {
        this.parent = parent;
        this.variables = new HashMap<>();
        this.isGlobal = parent != null && parent.isGlobal();
    }

    public Scope getParent() {
        return parent;
    }

    public boolean isGlobal() {
        return isGlobal;
    }

    public void declare(String name, Type type) {
        variables.put(name, type);
    }

    public Type lookup(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        if (parent != null) {
            return parent.lookup(name);
        }
        return null;
    }

    public boolean isDeclaredLocally(String name) {
        return variables.containsKey(name);
    }
}