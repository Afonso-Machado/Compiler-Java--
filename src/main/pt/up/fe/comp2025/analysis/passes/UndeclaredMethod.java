package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

/**
 * Checks if invoked methods are declared
 *
 */
public class UndeclaredMethod extends AnalysisVisitor {

    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethodCall(JmmNode methodInvocation, SymbolTable table) {
        // Check if method is present in the class
        String methodName = methodInvocation.get("call");
        if (table.getMethods().contains(methodName)) {
            return null;
        }

        // Check if class extends another class
        if (table.getSuper() != null) {
            return null;
        }

        // Check if method comes from imported class and not the superclass
        String caller = methodInvocation.getChild(0).get("name");
        if (table.getImports().contains(caller)) {
            return null;
        }

        // Method is neither from the class nor a super class
        addReport(Report.newError(
                Stage.SEMANTIC,
                methodInvocation.getLine(),
                methodInvocation.getColumn(),
                String.format("Method '%s' is not defined.", methodName),
                null
        ));

        return null;
    }

}
