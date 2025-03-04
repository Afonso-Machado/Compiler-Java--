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

    public static Type convertType(JmmNode typeNode) {

        // TODO: When you support new types, this must be updated
        var name = typeNode.get("name");
        var isArray = false;


        return new Type(name, isArray);
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public static Type getExprType(JmmNode expr) {
        String kind=expr.getKind();

        switch(kind){
            case "BinaryOp":
                String operation=expr.get("op");
                if(operation.equals("+") || operation.equals("-") || operation.equals("*") || operation.equals("/")){
                   return  new Type("int", false);
                }
                if(operation.equals("<") || operation.equals("&&")){
                    return new Type("boolean", false);
                }
                break;

            case "UnaryOp", "BooleanLiteral":
                  return new Type("boolean", false);

            case "ArrayAccess", "LengthAccess", "Integer":
                return new Type("int", false);

            case "ArrayCreation":
                return new Type("int", true);

            case "ObjectCreation":
                return new Type(expr.get("name"), false);

            case "Parenthesized":
                return getExprType(expr.getChild(0));

            case "Type":
                if(expr.hasAttribute("array")){
                    return  new Type(expr.get("array"), true);
                }

                return  new Type(expr.get("typeName"), false);
                //case "ThisReference":
            //case "Identifier":



        }
        System.out.println("Should not have a speccifc type");
        // TODO: Update when there are new types
        return new Type("int", false);
    }


}
