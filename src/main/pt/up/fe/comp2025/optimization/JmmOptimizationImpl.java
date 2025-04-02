package pt.up.fe.comp2025.optimization;

import org.antlr.v4.runtime.misc.Pair;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        //System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }
    public Boolean ConstantProp(JmmSemanticsResult semanticsResult){
        Boolean changes = false;
        JmmNode root = semanticsResult.getRootNode();
        List<String> variables_names = new ArrayList<>();
        List<JmmNode> values = new ArrayList<>();

        //loop for constant variables
        for (JmmNode assignStmt : root.getDescendants(Kind.ASSIGN_STMT)){

            JmmNode varRef = assignStmt.getChild(0);
            JmmNode expr = assignStmt.getChild(1);
            if(expr.getKind().equals("IntegerLiteral")){
                if(variables_names.contains(varRef.get("name"))){
                    values.set(variables_names.indexOf(varRef.get("name")),expr);
                }else {
                    variables_names.add(varRef.get("name"));
                    values.add(expr);
                }
            }
        }
        //loop to replace the variables by the constant values
        for (JmmNode varRefExpr : root.getDescendants(Kind.VAR_REF_EXPR)){
            //System.out.println(varRefExpr);
            if(variables_names.contains(varRefExpr.get("name")) && (varRefExpr.getIndexOfSelf() > 0 || !varRefExpr.getParent().getKind().equals("AssignStmt"))){
                varRefExpr.getParent().add(values.get(variables_names.indexOf(varRefExpr.get("name"))),varRefExpr.getIndexOfSelf()); //replace VarExpr for IntegerLiberal

                //look for the variable declarition to delete
                for(JmmNode VarDecl : root.getDescendants(Kind.VAR_DECL)){
                    if(VarDecl.get("name").equals(varRefExpr.get("name"))){
                        VarDecl.delete();
                        break;
                    }
                }
                //Delete all constant declarations
                for(JmmNode assignstm : root.getDescendants(Kind.ASSIGN_STMT)){
                    if(assignstm.getChild(0).get("name").equals(varRefExpr.get("name"))){
                        assignstm.delete();

                    }
                }
                varRefExpr.delete(); //Delete orignal VarExpr
                changes = true;
            }
        }

        return changes;

    }

    public Boolean ConstantFolding(JmmSemanticsResult semanticsResult){

        JmmNode root = semanticsResult.getRootNode();
        Boolean changes = false;
        //loop to grab the constant values
        for (JmmNode bnexpr : root.getDescendants(Kind.BINARY_EXPR)){

            JmmNode left = bnexpr.getChild(0);
            JmmNode right = bnexpr.getChild(1);
            if(left.getKind().equals("IntegerLiteral") && right.getKind().equals("IntegerLiteral")){
                List<String> kindHierarchy = List.of("IntegerLiteral");
                JmmNodeImpl integerLiteralNode = new JmmNodeImpl(kindHierarchy);
                String new_value;
                int leftValue = Integer.parseInt(left.get("value"));
                int rightValue = Integer.parseInt(right.get("value"));
                switch (bnexpr.get("op")) {
                    case "+":
                        new_value = String.valueOf(leftValue + rightValue);
                        break;
                    case "-":
                        new_value = String.valueOf(leftValue - rightValue);
                        break;
                    case "*":
                        new_value = String.valueOf(leftValue * rightValue);
                        break;
                    case "/":
                            new_value = String.valueOf(leftValue / rightValue);

                    default:
                        new_value = "Error: Unsupported operator";
                        break;
                }
                integerLiteralNode.put("value", new_value);
                bnexpr.getParent().add(integerLiteralNode,bnexpr.getIndexOfSelf());
                bnexpr.delete();
                changes = true;
            }
        }

        return changes;

    }
    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {

        Boolean keepGoing = true;

        while (keepGoing) {
            Boolean changesInCurrentIteration = false;

            if (ConstantProp(semanticsResult)) changesInCurrentIteration = true;

            if (ConstantFolding(semanticsResult)) changesInCurrentIteration = true;

            if (!changesInCurrentIteration) keepGoing = false;

        }

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }


}
