package tinycc.implementation.statement;

import tinycc.diagnostic.Diagnostic;
import tinycc.implementation.Scope;
import tinycc.implementation.type.Type;

public class EmptyStatement extends Statement {

    @Override
    public String toString() {
        return "Empty[]";
    }

    @Override
    public void checkSemantics(Scope scope, Type currentFunction, Diagnostic diag) {
        // Nothing to check
    }
}