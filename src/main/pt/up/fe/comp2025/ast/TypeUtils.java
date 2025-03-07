package pt.up.fe.comp2025.ast;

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
    public static Type getExprType(JmmNode expr) {
        String kind=expr.getKind();

        switch (kind) {
            case "Parenthesized":
                return getExprType(expr.getChild(0));
            case "ArrayAccess":
                return new Type("int", false); // TODO - Look at table
            case "NewClass":
                return new Type(expr.get("name"), false);
            case "NewArray", "ArrayLiteral":
                return new Type("int", true);
            case "MethodCall":
                return new Type("int", false); // TODO - Look at table
            case "ArrayLength", "IntegerLiteral":
                return new Type("int", false);
            case "Not", "BooleanLiteral":
                return new Type("boolean", false);
            case "BinaryExpr":
                return new Type("int", false); // TODO - Look at table
            case "VarRefExpr":
                return new Type("int", false); // TODO - Look at table
            case "This":
                return new Type("int", false); // TODO - Look at table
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
