package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.List;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static Type newIntType() {
        return new Type("int", false);
    }

    /**
     * Receives a JmmNode of Kind.TYPE and returns its {@link Type}
     */
    public static Type convertType(JmmNode typeNode) {

        // Getting TYPE node info
        var name = typeNode.get("name");
        var isArray = typeNode.getBoolean("isArray", false);
        var isVarArg = typeNode.getBoolean("isVarArg", false);

        // Storing TYPE node info
        var type = new Type(name, isArray);
        type.putObject("isVarArg", isVarArg);

        return type;
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public Type getExprType(JmmNode expr) {
        String kind=expr.getKind();

        switch (kind) {
            case "Parenthesized":
                return getExprType(expr.getChild(0));
            case "ArrayLength", "IntegerLiteral":
                return new Type("int", false);
            case "ArrayAccess":
                JmmNode current_method_acess = expr.getAncestor(Kind.METHOD_DECL).get();
                List<String> method_params = table.getParameters(current_method_acess.get("name")).stream()
                        .map(Symbol::getName).toList();
                if(current_method_acess.getBoolean("isStatic", false) && method_params.contains(expr.getChild(0).get("name"))){
                    return new Type("String", false);
                } else {
                    return new Type("int", false);
                }
            case "BinaryExpr":
                switch (expr.get("op")) {
                    case "+", "-", "/", "*":
                        return new Type("int", false);
                    case "<", "&&":
                        return new Type("boolean", false);
                }
            case "NewClass":
                return new Type(expr.get("name"), false);
            case "NewArray", "ArrayLiteral":
                return new Type("int", true);
            case "MethodCall":
                JmmNode pari = expr.getParent();

                // Imported method calls
                if (table.getImports().contains(getExprType(expr.getChild(0)).getName())) {
                    if (pari.getKind().equals("AssignStmt")){
                        return getExprType(pari.getChild(0));
                    }  else if (pari.getKind().equals("ArrayAssignStmt")) {
                        Type exprType = getExprType(pari.getChild(0));
                        return new Type(exprType.getName(), false);
                    }
                    else if (pari.getKind().equals("ReturnStmt")) {
                        JmmNode current_method = pari.getAncestor(Kind.METHOD_DECL).get();
                        return convertType(current_method.getChild(0));
                    } else if (pari.getKind().equals("ExprStmt")) {
                        return new Type("void", false);
                    }
                    else {
                        throw new RuntimeException(String.format("Imported call not supported when parent is of kind %s", pari.getKind()));
                    }
                } else {
                    // Not imported method call
                    return table.getReturnType(expr.get("call"));
                }
            case "Not", "BooleanLiteral":
                return new Type("boolean", false);
            case "VarRefExpr":
                // Get method where var ref is being used
                JmmNode parent=expr.getParent();
                while(!parent.getKind().equals( "MethodDecl")){
                    parent = parent.getParent();
                }
                String methodName=parent.get("name");

                // Look up table to see the var's type
                return table.getLocalVariables(methodName).stream()
                        .filter(var -> var.getName().equals(expr.get("name")))
                        .map(Symbol::getType)
                        .findFirst()
                        .or(() -> table.getParameters(methodName).stream()
                                .filter(param -> param.getName().equals(expr.get("name")))
                                .map(Symbol::getType)
                                .findFirst())
                        .or(() -> table.getFields().stream()
                                .filter(field -> field.getName().equals(expr.get("name")))
                                .map(Symbol::getType)
                                .findFirst())
                        .or(() -> table.getImports().stream()
                                .filter(imp -> imp.equals(expr.get("name")))
                                .map(impName ->new Type(impName, false))
                                .findFirst())
                        .orElseThrow(() -> new RuntimeException("Variable '" + expr.get("name") + "' not found in symbol table."));
            case "This":
                return new Type(table.getClassName(), false);
            default:
                throw new RuntimeException("Node Kind '" + kind + "' is not recognized as an expression");
        }
    }


}
