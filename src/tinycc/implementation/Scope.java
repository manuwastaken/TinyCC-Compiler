package tinycc.implementation;

import java.util.HashMap;
import java.util.Map;

public class Scope {
    private final Scope parent;
    private final Map<String, DeclarationInfo> symbols;

    public Scope(Scope parent) {
        this.parent = parent;
        this.symbols = new HashMap<>();
    }

    public DeclarationInfo lookup(String name) {
        DeclarationInfo decl = symbols.get(name);
        if (decl != null) return decl;
        if (parent != null) return parent.lookup(name);
        return null;
    }

    public DeclarationInfo lookupLocal(String name) {
        return symbols.get(name);
    }

    public boolean declare(String name, DeclarationInfo decl) {
        if (symbols.containsKey(name)) return false;
        symbols.put(name, decl);
        return true;
    }

    public void put(String name, DeclarationInfo decl) {
        symbols.put(name, decl);
    }

    public Scope getParent() {
        return parent;
    }
}
