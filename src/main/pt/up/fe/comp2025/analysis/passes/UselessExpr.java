package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

public class UselessExpr extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.EXPR_STMT, this::exprStmt);

    }

    private Void exprStmt(JmmNode expr, SymbolTable table) {
        if(!expr.getChild(0).getKind().equals("MethodCall")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    expr.getLine(),
                    expr.getColumn(),
                    "Expression cannot be left hanging.",
                    null
            ));
        }
        return null;
    }

}
