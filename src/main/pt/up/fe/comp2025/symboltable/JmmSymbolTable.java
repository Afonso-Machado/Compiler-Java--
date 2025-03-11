package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.*;
import java.util.stream.Collectors;

public class JmmSymbolTable extends AJmmSymbolTable {

    private final List<String> imports;
    private final String className;
    private final String superName;
    private final List<Symbol> fields;
    private final List<String> methods;
    private final Map<String, Type> returnTypes;
    private final Map<String, List<Symbol>> params;
    private final Map<String, List<Symbol>> locals;


    public JmmSymbolTable(List<String> imports,
                          String className,
                          String superName,
                          List<Symbol> fields,
                          List<String> methods,
                          Map<String, Type> returnTypes,
                          Map<String, List<Symbol>> params,
                          Map<String, List<Symbol>> locals) {

        this.imports = imports;
        this.className = className;
        this.superName = superName;
        this.fields = fields;
        this.methods = methods;
        this.returnTypes = returnTypes;
        this.params = params;
        this.locals = locals;
    }

    @Override
    public List<String> getImports() {
        return imports;
    }

    @Override
    public String getClassName() {
        return className;
    }

    @Override
    public String getSuper() {
        return superName;
    }

    @Override
    public List<Symbol> getFields() {
        return fields;
    }


    @Override
    public List<String> getMethods() {
        return methods;
    }


    @Override
    public Type getReturnType(String methodSignature) {
        return returnTypes.get(methodSignature);
    }

    @Override
    public List<Symbol> getParameters(String methodSignature) {
        return params.get(methodSignature);
    }

    @Override
    public List<Symbol> getLocalVariables(String methodSignature) {
        return locals.get(methodSignature);
    }

    @Override
    public String toString() {
        return print();
    }

    public Type getVariableType(String varName, String methodName) {
        // Look up variable in local variables first, then parameters, then fields
        return this.getLocalVariables(methodName).stream()
                .filter(var -> var.getName().equals(varName))
                .map(Symbol::getType)
                .findFirst()
                .or(() -> this.getParameters(methodName).stream()
                        .filter(param -> param.getName().equals(varName))
                        .map(Symbol::getType)
                        .findFirst())
                .or(() -> this.getFields().stream()
                        .filter(field -> field.getName().equals(varName))
                        .map(Symbol::getType)
                        .findFirst())
                .or(() -> this.getImports().stream()
                        .filter(imp -> imp.equals(varName))
                        .map(impName ->new Type(impName, false))
                        .findFirst())
                .orElseThrow(() -> new RuntimeException("Variable '" + varName + "' not found in symbol table."));
    }


}
