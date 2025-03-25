package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

public class VoidInMain extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.PARAM, this::visitParam);
    }

    private Void visitVarDecl(JmmNode node, SymbolTable table) {
        Type varType = TypeUtils.convertType(node.getObject("typeNode", JmmNode.class));

        if (varType.getName().equals("void")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    String.format("Variables can't be declared with type void."),
                    null
            ));
        }

        return null;
    }

    private Void visitMethodDecl(JmmNode node, SymbolTable table) {
        Type returnType = TypeUtils.convertType(node.getObject("returnType", JmmNode.class));

        if (returnType.getName().equals("void") && !node.get("name").equals("main")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    String.format("Void can only be used as a return type in the main method not in method '%s'.", node.get("name")),
                    null
            ));
        }

        return null;
    }

    private Void visitParam(JmmNode node, SymbolTable table) {
        Type paramType = TypeUtils.convertType(node.getObject("typeNode", JmmNode.class));

        if (paramType.getName().equals("void")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    String.format("Void can only be used as a return type of main and not as a parameter type."),
                    null
            ));
        }

        return null;
    }
}
