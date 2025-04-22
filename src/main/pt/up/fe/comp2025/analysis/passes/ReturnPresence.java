package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;

public class ReturnPresence extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    public Void visitMethodDecl(JmmNode method, SymbolTable table){

        Type returnType = table.getReturnType(method.get("name"));

        //First check if method has return stmt
        if(method.getDescendants(Kind.RETURN_STMT).isEmpty() && !returnType.getName().equals("void")){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    String.format("Method %s has no return statement",
                            method.get("name")),
                    null)
            );
        }

        //Second check if the return stmt is the last child of the method
        if(!method.getChildren().get(method.getChildren().size() - 1).getKind().equals("ReturnStmt") && !returnType.getName().equals("void")){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    String.format("The last statement of Method %s should be a return statement",
                            method.get("name")),
                    null)
            );
        }

        //third check if there is more than one return statment
        if(method.getDescendants(Kind.RETURN_STMT).size() > 1){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    method.getLine(),
                    method.getColumn(),
                    String.format("There is more than one return statement"),
                    null)
            );
        }
        return null;
    }
}
