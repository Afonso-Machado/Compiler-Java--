package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class MainParamCheck extends AnalysisVisitor {
    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.PARAM, this::visitParam);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }

    private Void visitParam(JmmNode param, SymbolTable table) {
        // Only interested in the main method
        if (!currentMethod.equals("main")) {
            return null;
        }

        // Check if param is String array
        JmmNode paramTypeNode = param.getObject("typeNode", JmmNode.class);
        Type paramType = TypeUtils.convertType(paramTypeNode);
        if (!paramType.getName().equals("String") || !paramType.isArray()) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    param.getLine(),
                    param.getColumn(),
                    String.format("Main method only accepts a parameter of type 'Type [name=String, isArray=true]', '%s' given.",
                            paramType),
                    null)
            );
        }

        return null;
    }
}
