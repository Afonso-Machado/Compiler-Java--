package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class VarArgsOutsideParameters extends AnalysisVisitor{

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        if(method.getObject("returnType", JmmNode.class).getBoolean("isVarArg", false)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    "VarArgs can only be used in parameters.",
                    null)
            );
        }
        return null;
    }
    private Void visitVarDecl(JmmNode varDecl, SymbolTable table) {
        if(varDecl.getObject("typeNode", JmmNode.class).getBoolean("isVarArg", false)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    varDecl.getLine(),
                    varDecl.getColumn(),
                    "VarArgs can only be used in parameters.",
                    null)
            );
        }
        return null;
    }


}
