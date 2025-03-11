package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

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
            case "ArrayAccess":
                return new Type("int", false);
            case "NewClass":
                return new Type(expr.get("name"), false);
            case "NewArray", "ArrayLiteral":
                return new Type("int", true);
            case "MethodCall":
                return table.getReturnType(expr.get("call"));
            case "ArrayLength", "IntegerLiteral":
                return new Type("int", false);
            case "Not", "BooleanLiteral":
                return new Type("boolean", false);
            case "BinaryExpr":
                return new Type("int", false);
            case "VarRefExpr":
                JmmNode parent=expr.getParent();
                while(!parent.getKind().equals( "MethodDecl")){
                    parent = parent.getParent();
                }
                String methodName=parent.get("name");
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

/*case "BinaryOp":
    String operation=expr.get("op");
    if(operation.equals("+") || operation.equals("-") || operation.equals("*") || operation.equals("/")){
       return  new Type("int", false);
    }
    if(operation.equals("<") || operation.equals("&&")){
        return new Type("boolean", false);
    }
    break;
*/
