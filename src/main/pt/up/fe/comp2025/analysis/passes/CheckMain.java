package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;

public class CheckMain extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_REF_EXPR, this::visitVarRefExpr);
    }


    private Void visitVarRefExpr(JmmNode node, SymbolTable table) {

        JmmNode currentMethod = node.getAncestor(Kind.METHOD_DECL).get();

        List<String> field_names = table.getFields().stream()
                .map(Symbol::getName).toList();

        if(currentMethod.getBoolean("isStatic", false) && field_names.contains(node.get("name"))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    " Found field access inside a static method.",
                    null
            ));
        }


        return null;
    }
    private Void visitMethodDecl(JmmNode node, SymbolTable table) {
        JmmNode returnTypeNode = node.getObject("returnType", JmmNode.class);
        Type returnType = TypeUtils.convertType(returnTypeNode);

        // If method is static it should be main
        if (!node.get("name").equals("main") && node.getBoolean("isStatic", false)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "Only the 'main' method can be declared as static.",
                    null
            ));
        }

        // Return type must be void
        if (node.getBoolean("isStatic", false) && !returnType.getName().equals("void")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "Static methods must return void.",
                    null
            ));
        }

        return null;
    }

}
