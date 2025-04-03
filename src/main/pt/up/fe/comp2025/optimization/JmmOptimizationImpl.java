package pt.up.fe.comp2025.optimization;

import org.antlr.v4.runtime.misc.Pair;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ast.Kind;

import java.util.*;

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
        //Backpropagation
        //condiçao para ver a redefinçao esta errada
        Boolean changes = false;
        JmmNode root = semanticsResult.getRootNode();
        List<String> variables_names = new ArrayList<>();
        List<JmmNode> values = new ArrayList<>(); //nao é suposto se rlista mas sim um valor uncio

        //Look for the first constant value
        for (JmmNode assignStmt : root.getDescendants(Kind.ASSIGN_STMT)){
            JmmNode varRef = assignStmt.getChild(0);
            JmmNode expr = assignStmt.getChild(1);

            if(expr.getKind().equals("IntegerLiteral")){
                variables_names.add(varRef.get("name"));
                values.add(expr);
                break;
            }
        }


        //Delete constant declaration
        for(JmmNode assignstm : root.getDescendants(Kind.ASSIGN_STMT)){
            if(assignstm.getChild(0).get("name").equals(variables_names.get(0))){
                assignstm.delete();
                break;
            }

        }

        //loop to replace the variables by the constant value
        for (JmmNode varRefExpr : root.getDescendants(Kind.VAR_REF_EXPR)){
            //iterar sobre os varreft ou seja as varias os symbolos que posso substiruir pelo valor constante

            //este if é basicamente para ver se o symbolo que vou substituir não é algo que esta à esquerda de um igual b = .... não posso substiruir o b
            if(variables_names.contains(varRefExpr.get("name")) && (varRefExpr.getIndexOfSelf() > 0 || !varRefExpr.getParent().getKind().equals("AssignStmt"))){
                varRefExpr.getParent().add(values.get(variables_names.indexOf(varRefExpr.get("name"))),varRefExpr.getIndexOfSelf()); //adicionar o literal

                varRefExpr.delete(); //Delete o varexpr original
                changes = true;
            }

            //esta parte é para a propagação quando estou a redefinir a constante b = 10 e mais à frente tenho b = 11 our b = b+ 1 tenho que parar ai;

            Optional<JmmNode> assignStmtAncestor = varRefExpr.getAncestor("AssignStmt"); //buscar o assignstmt mais proxima do varreft que estamos a explorar
            if (assignStmtAncestor.isPresent()) {
                JmmNode assignStmt = assignStmtAncestor.get(); //vou busvcar o actual antecestor
                //nao parar so a olhar para o siimbolo do lado esquerdo do igual b = b + 1; ele para quando ve o b da esquerda e nao subitui o b da direita eplo valor, b = 10 é outro caso
                if (assignStmt.getChild(0).get("name").equals(variables_names.get(0)) ) { //o if para ver se a condiçao esta redefinidas nao esta bem!!! <--------
                    return true;
                }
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
            System.out.println("vou fazer o folding!");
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
