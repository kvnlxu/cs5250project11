import java.util.*;

public class SymbolTable {
    public enum Kind { STATIC, FIELD, ARG, VAR, NONE }

    private static class Symbol {
        String type;
        Kind kind;
        int index;
    }

    private Map<String, Symbol> classScope = new HashMap<>();
    private Map<String, Symbol> subroutineScope = new HashMap<>();
    private Map<Kind, Integer> indices = new HashMap<>();

    public SymbolTable() {
        indices.put(Kind.STATIC, 0);
        indices.put(Kind.FIELD, 0);
        indices.put(Kind.ARG, 0);
        indices.put(Kind.VAR, 0);
    }

    public void startSubroutine() {
        subroutineScope.clear();
        indices.put(Kind.ARG, 0);
        indices.put(Kind.VAR, 0);
    }

    public void define(String name, String type, Kind kind) {
        Symbol s = new Symbol();
        s.type = type; s.kind = kind; s.index = indices.get(kind);
        indices.put(kind, s.index + 1);
        if (kind == Kind.STATIC || kind == Kind.FIELD) classScope.put(name, s);
        else subroutineScope.put(name, s);
    }

    public int varCount(Kind kind) { return indices.get(kind); }

    public Kind kindOf(String name) {
        if (subroutineScope.containsKey(name)) return subroutineScope.get(name).kind;
        if (classScope.containsKey(name)) return classScope.get(name).kind;
        return Kind.NONE;
    }

    public String typeOf(String name) {
        if (subroutineScope.containsKey(name)) return subroutineScope.get(name).type;
        return classScope.get(name).type;
    }

    public int indexOf(String name) {
        if (subroutineScope.containsKey(name)) return subroutineScope.get(name).index;
        return classScope.get(name).index;
    }
}