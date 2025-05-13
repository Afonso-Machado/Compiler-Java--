package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;

public class DuplicatedVarsAndMethods extends AnalysisVisitor {
    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
        addVisit(Kind.PARAM, this::visitParam);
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
            //redefinition of parameter
            List<String> parameters = table.getParameters(currentMethod).stream()
                    .map(Symbol::getName).toList();

            if(parameters.contains(var.get("name"))) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        var.getLine(),
                        var.getColumn(),
                        String.format("Local variable '%s' redefined a parameter in method %s.",
                                var.get("name"), currentMethod),
                        null)
                );
            }
        }

        return null;
    }

    private Void visitParam(JmmNode param, SymbolTable table) {
        if (table.getParameters(currentMethod).stream().filter(f -> f.getName().equals(param.get("name"))).count() != 1) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    param.getLine(),
                    param.getColumn(),
                    "Duplicated parameters.",
                    null)
            );
        };

        return null;
    }
}
