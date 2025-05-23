package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

/**
 * Checks for semantic correctness of array access, assignment, and initialization.
 *
 * Ensures:
 * - Array access is done on valid arrays with integer indices.
 * - Array assignments assign values of the correct type.
 * - Array literals contain only elements of the expected type.
 */
public class ArraySemanticsCheck extends AnalysisVisitor {


    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.ARRAY_LITERAL, this::visitArrayLiteral);
        addVisit(Kind.ARRAY_ASSIGN_STMT, this::visitArrayAssign);
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
    }

    /**
     * Checks that array access is done on a valid array and uses an integer index.
     */
    private Void visitArrayAccess(JmmNode arrayAccess, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);

        JmmNode array = arrayAccess.getChild(0);
        JmmNode index = arrayAccess.getChild(1);
        Type arrayType = typeUtils.getExprType(array);
        Type indexType = typeUtils.getExprType(index);
        System.out.println("Array: " + arrayType);
        JmmNode currentMethod = arrayAccess.getAncestor(Kind.METHOD_DECL).get();
        System.out.println("Current method: " + currentMethod.get("name"));
        if (!arrayType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Attempting to access a non-array type.",
                    null)
            );
        }

        if (!arrayType.getName().equals("int") && !(currentMethod.getBoolean("isStatic", false) && arrayType.getName().equals("String"))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    String.format("Base of array access must be an array of ints, it is instead '%s'",
                            arrayType),
                    null)
            );
        }

        if (!indexType.getName().equals("int")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Array index must be of type int.",
                    null)
            );
        }

        return null;
    }

    /**
     * Checks that array literals contain only elements of a consistent type.
     */
    private Void visitArrayLiteral(JmmNode arrayLiteral, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        Type expectedType = new Type("int", false); // Assume int[]

        for (JmmNode element : arrayLiteral.getChildren()) {
            Type elementType = typeUtils.getExprType(element);

            if (!elementType.equals(expectedType)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        arrayLiteral.getLine(),
                        arrayLiteral.getColumn(),
                        String.format("Array initializer type mismatch. Expected 'int', but found '%s'.",
                                elementType.getName()),
                        null)
                );
            }
        }

        return null;
    }

    /**
     * Ensures that array assignments are valid.
     */
    private Void visitArrayAssign(JmmNode arrayAssign, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        JmmNode array = arrayAssign.getChild(0);
        JmmNode index = arrayAssign.getChild(1);
        JmmNode value = arrayAssign.getChild(2);

        if (!Kind.check(array, Kind.VAR_REF_EXPR)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    String.format("On the left side must be a VarRefExpr, found %s.",
                            array.getKind()),
                    null)
            );

            return null;
        }

        Type arrayType = typeUtils.getExprType(array);
        Type indexType = typeUtils.getExprType(index);
        Type valueType = typeUtils.getExprType(value);

        if (!arrayType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    "Assignment target must be an array.",
                    null)
            );
        }

        //check if index is integer or unknown
        if (!indexType.equals(new Type("int", false))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    "Index of an array access must be of type int.",
                    null)
            );
        }

        if (!valueType.equals(new Type("int", false)) && !valueType.equals(new Type("unknown", false))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    "Array assignment value must be of type int.",
                    null)
            );
        }

        return null;
    }

    /**
     * Checks that arrays are only declared with type int.
     */
    private Void visitVarDecl(JmmNode varDecl, SymbolTable table) {
        JmmNode typeNode = varDecl.getObject("typeNode", JmmNode.class);
        Type varType = TypeUtils.convertType(typeNode);

        if (varType.isArray() && !varType.getName().equals("int")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    typeNode.getLine(),
                    typeNode.getColumn(),
                    "Detected unsupported feature: arrays that are not 'int[]' or 'int...' outside of the first parameter of the main method. Although the provided code might be valid in Java, this compiler does not support it because it is not required by the project specification.",
                    null)
            );
        }

        return null;
    }

}
