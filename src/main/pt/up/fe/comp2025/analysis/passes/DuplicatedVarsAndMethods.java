package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class DuplicatedVarsAndMethods extends AnalysisVisitor {
    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        if(table.getMethods().stream().filter(f -> f.equals(method.get("name"))).toList().size() > 1){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    "Duplicated methods.",
                    null)
            );
        }
        return null;
    }

    private Void visitVarDecl(JmmNode var, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);

        // If no method visited, then we are dealing with fields
        if (currentMethod == null) {
            if(table.getFields().stream().filter(f -> f.getName().equals(var.get("name"))).toList().size() > 1){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        var.getLine(),
                        var.getColumn(),
                        "Duplicated fields.",
                        null)
                );
            }
        } else {
            if(table.getLocalVariables(currentMethod).stream().filter(f -> f.getName().equals(var.get("name"))).toList().size() > 1){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        var.getLine(),
                        var.getColumn(),
                        "Duplicated locals.",
                        null)
                );
            }
        }

        return null;
    }
}
