package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

public class ImportedType extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.VAR_DECL, this::visitVarDecl);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.PARAM, this::visitParam);
    }

    private Void visitParam(JmmNode param, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        System.out.println(param.getChild(0));

        Type paramType = TypeUtils.convertType(param.getObject("typeNode", JmmNode.class));

        // Only concerned with types related to Classes
        if (!paramType.getName().equals("int") && !paramType.getName().equals("boolean") && !paramType.getName().equals("void")) {
            // Check if var type is the defined class
            if (paramType.getName().equals(table.getClassName())) return null;

            // Check if var type is String (implicitly imported)
            if (paramType.getName().equals("String")) return null;

            // If class type is not imported then throw an error
            if (!table.getImports().contains(paramType.getName())) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        Integer.parseInt(param.get("lineStart")),
                        Integer.parseInt(param.get("colStart")),
                        String.format("Undeclared type '%s', probably missing import", paramType.getName()),
                        null
                ));
            }
        }


        return null;
    }
    private Void visitVarDecl(JmmNode node, SymbolTable table){
        TypeUtils typeUtils = new TypeUtils(table);
        Type varType = TypeUtils.convertType(node.getObject("typeNode", JmmNode.class));

        // Only concerned with types related to Classes
        if (!varType.getName().equals("int") && !varType.getName().equals("boolean") && !varType.getName().equals("void")) {
            // Check if var type is the defined class
            if (varType.getName().equals(table.getClassName())) return null;

            // Check if var type is String (implicitly imported)
            if (varType.getName().equals("String")) return null;

            // If class type is not imported then throw an error
            if (!table.getImports().contains(varType.getName())) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        Integer.parseInt(node.get("lineStart")),
                        Integer.parseInt(node.get("colStart")),
                        String.format("Undeclared type '%s', probably missing import", varType.getName()),
                        null
                ));
            }
        }

        return null;
    }

    private Void visitMethodDecl(JmmNode node, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        Type returnType = TypeUtils.convertType(node.getObject("returnType", JmmNode.class));

        // Only concerned with types related to Classes
        if (!returnType.getName().equals("int") && !returnType.getName().equals("boolean") && !returnType.getName().equals("void")) {
            // Check if var type is the defined class
            if (returnType.getName().equals(table.getClassName())) return null;

            // Check if var type is String (implicitly imported)
            if (returnType.getName().equals("String")) return null;

            // If class type is not imported then throw an error
            if (!table.getImports().contains(returnType.getName())) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        Integer.parseInt(node.get("lineStart")),
                        Integer.parseInt(node.get("colStart")),
                        String.format("Undeclared type '%s', probably missing import", returnType.getName()),
                        null
                ));
            }
        }

        return null;
    }

}
