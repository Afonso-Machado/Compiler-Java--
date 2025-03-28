package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class LengthProperty extends AnalysisVisitor {
    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_LENGTH, this::visitArrayLength);
    }

    private Void visitArrayLength(JmmNode node, SymbolTable table){
        TypeUtils typeUtils = new TypeUtils(table);
        JmmNode expr = node.getChild(0);
        String property = node.get("property");

        // Check if left expression is an int array
        if (!typeUtils.getExprType(expr).equals(new Type("int", true))) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "Can only access length property on arrays of type int.",
                    null
            ));
        }

        // Check if property is length
        if (!property.equals("length")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "Detected unsupported feature: access to properties that are not 'length'. Although the provided code might be valid in Java, this compiler does not support it because it is not required by the project specification.",
                    null
            ));
        }

        return null;
    }
}
