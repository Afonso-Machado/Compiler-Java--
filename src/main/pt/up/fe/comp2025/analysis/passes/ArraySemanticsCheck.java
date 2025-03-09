package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;
import pt.up.fe.specs.util.SpecsCheck;

/**
 * Checks for semantic correctness of array access, assignment, and initialization.
 *
 * Ensures:
 * - Array access is done on valid arrays with integer indices.
 * - Array assignments assign values of the correct type.
 * - Array literals contain only elements of the expected type.
 */
public class ArraySemanticsCheck extends AnalysisVisitor {

    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(Kind.ARRAY_LITERAL, this::visitArrayLiteral);
        addVisit(Kind.ARRAY_ASSIGN_STMT, this::visitArrayAssign);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }

    /**
     * Checks that array access is done on a valid array and uses an integer index.
     */
    private Void visitArrayAccess(JmmNode arrayAccess, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        JmmNode array = arrayAccess.getChild(0);
        JmmNode index = arrayAccess.getChild(1);
        Type arrayType = TypeUtils.getExprType(array);
        Type indexType = TypeUtils.getExprType(index);
        System.out.println(array + " " + arrayType);
        if (!arrayType.isArray() && !isVarargsParameter(array, table, currentMethod)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAccess.getLine(),
                    arrayAccess.getColumn(),
                    "Attempting to access a non-array type.",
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
        if (arrayLiteral.getNumChildren() == 0) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayLiteral.getLine(),
                    arrayLiteral.getColumn(),
                    "Cannot infer type of empty array literal.",
                    null)
            );
            return null;
        }

        Type expectedType = new Type("int", false); // Assume int[]

        for (JmmNode element : arrayLiteral.getChildren()) {
            Type elementType = TypeUtils.getExprType(element);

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
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        JmmNode array = arrayAssign.getChild(0);
        JmmNode index = arrayAssign.getChild(1);
        JmmNode value = arrayAssign.getChild(2);
        System.out.println(value);
        Type arrayType = TypeUtils.getExprType(array);
        Type indexType = TypeUtils.getExprType(index);
        Type valueType = TypeUtils.getExprType(value);

        if (!arrayType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    "Assignment target must be an array.",
                    null)
            );
        }

        if (!indexType.getName().equals("int")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    arrayAssign.getLine(),
                    arrayAssign.getColumn(),
                    "Array index must be of type int.",
                    null)
            );
        }

        if (!valueType.equals(new Type("int", false))) {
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


    private boolean isVarargsParameter(JmmNode varRef, SymbolTable table, String currentMethod) {
        String varName = varRef.get("name");

        return table.getParameters(currentMethod).stream()
                .filter(param -> param.getName().equals(varName))
                .anyMatch(param -> param.getType().getObject("isVarArg") != null );
    }
}
