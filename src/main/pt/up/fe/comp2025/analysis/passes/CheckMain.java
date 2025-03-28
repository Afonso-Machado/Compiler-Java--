package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class CheckMain extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    private Void visitMethodDecl(JmmNode node, SymbolTable table) {
        JmmNode returnTypeNode = node.getObject("returnType", JmmNode.class);
        Type returnType = TypeUtils.convertType(returnTypeNode);

        // If method is main then it should be static
        if (node.get("name").equals("main") && !node.getBoolean("isStatic", false)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "The 'main' method should be declared as static.",
                    null
            ));
        }

        // Return type must be void
        if (node.get("name").equals("main") && !returnType.getName().equals("void")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "The 'main' method should return void.",
                    null
            ));
        }

        return null;
    }

}
