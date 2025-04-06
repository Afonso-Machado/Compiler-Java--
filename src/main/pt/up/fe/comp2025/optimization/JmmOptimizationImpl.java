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

    public Boolean ConstantProp(JmmSemanticsResult semanticsResult) {
        Boolean changes = false;
        for (JmmNode classNode : semanticsResult.getRootNode().getChildren("ClassDecl")) {
            // For each method, process all statements in order
            for (JmmNode methodNode : classNode.getChildren("MethodDecl")) {
                // Create a map for each method's scope
                Map<String, String> constantValues = new HashMap<>();
                for (JmmNode stmt : methodNode.getChildren("Stmt")) {
                    changes = changes || processStatementForPropagation(stmt, constantValues);
                }
            }
        }
        return changes;
    }

    private Boolean processStatementForPropagation(JmmNode stmt, Map<String, String> constantValues) {
        Boolean changes = false;

        if (stmt.getKind().equals("AssignStmt")) {
            // Handle assignment statements (var = expr)
            JmmNode lhs = stmt.getChild(0);
            JmmNode rhs = stmt.getChild(1);
            String varName = lhs.get("name");

            // First, replace any variable referances in the right-hand expression
            // with their constant values from our map
            changes = changes || replaceVariablesInExpr(rhs, constantValues);

            // Then update our constant map based on the assignment
            if (rhs.getKind().equals("IntegerLiteral")) {
                // If RHS is now a direct integer literal, record this as a constant
                constantValues.put(varName, rhs.get("value"));
            } else {
                // Otherwise, variable is no longer a constant
                constantValues.remove(varName);
            }
        } else if (stmt.getKind().equals("ReturnStmt")) {
            // Handle return statements - propagate constants in the return expression
            JmmNode expr = stmt.getChild(0);
            changes = changes || replaceVariablesInExpr(expr, constantValues);
        }

        return changes;
    }

    private Boolean replaceVariablesInExpr(JmmNode expr, Map<String, String> constantValues) {
        Boolean changes = false;

        // If this is a variable reference, check if we can replace it with a constant
        if (expr.getKind().equals("VarRefExpr")) {
            String varName = expr.get("name");
            if (constantValues.containsKey(varName)) {
                // Create a new IntegerLiteral node with the constant value
                JmmNodeImpl constNode = new JmmNodeImpl(List.of("IntegerLiteral"));
                constNode.put("value", constantValues.get(varName));
                // Replace the variable reference with the constant in the AST
                expr.getParent().add(constNode, expr.getIndexOfSelf());
                expr.delete();
                changes = true;
            }
        }

        // Process children recursively, to replace any variables in nested expressions
        for (int i = 0; i < expr.getNumChildren(); i++) {
            Boolean childChanges = replaceVariablesInExpr(expr.getChild(i), constantValues);
            changes = changes || childChanges;
        }

        return changes;
    }

    public Boolean ConstantFolding(JmmSemanticsResult semanticsResult) {
        Boolean changes = false;

        // Process statements in program order
        for (JmmNode classNode : semanticsResult.getRootNode().getChildren("ClassDecl")) {
            // For each method, process all statements in order
            for (JmmNode methodNode : classNode.getChildren("MethodDecl")) {
                for (JmmNode stmt : methodNode.getChildren("Stmt")) {
                    // For each statement, try to fold constant expressions
                    changes =changes ||  foldConstantsInStatement(stmt);
                }
            }
        }

        return changes;
    }

    private Boolean foldConstantsInStatement(JmmNode node) {
        Boolean changes = false;

        // First fold in children (bottom-up traversal)
        // We need to start at the leaves of the expression tree
        // because we want to fold the innermost expressions first
        for (int i = 0; i < node.getNumChildren(); i++) {
            changes = changes ||  foldConstantsInStatement(node.getChild(i));
        }


        // Handle parentheses by "unwrapping" them
        if (node.getKind().equals("Parenthesized") && node.getNumChildren() == 1) {
            JmmNode child = node.getChild(0);
            node.getParent().add(child, node.getIndexOfSelf());
            node.delete();
            changes = true;
        }
        // Check if this node is a binary expression that can be folded
        else if (node.getKind().equals("BinaryExpr")) {
            JmmNode left = node.getChild(0);
            JmmNode right = node.getChild(1);

            // Check if both operands are now constant literals
            if (left.getKind().equals("IntegerLiteral") && right.getKind().equals("IntegerLiteral")) {
                int leftValue = Integer.parseInt(left.get("value"));
                int rightValue = Integer.parseInt(right.get("value"));
                int result;

                switch (node.get("op")) {
                    case "+": result = leftValue + rightValue; break;
                    case "-": result = leftValue - rightValue; break;
                    case "*": result = leftValue * rightValue; break;
                    case "/":
                        if (rightValue == 0) return changes; // Skip division by zero
                        result = leftValue / rightValue;
                        break;
                    default: return changes;
                }
                // Create a new literal node with the computed result
                JmmNodeImpl folded = new JmmNodeImpl(List.of("IntegerLiteral"));
                folded.put("value", String.valueOf(result));

                // Replace the entire expression with the computed literal
                node.getParent().add(folded, node.getIndexOfSelf());
                node.delete();
                changes = true;
            }
        }

        return changes;
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {
        Boolean changes;
        int iterations = 0;

        do {
            changes = false;

            // Run propagation and folding in sequence for each iteration
            changes = changes || ConstantProp(semanticsResult);
            changes = changes || ConstantFolding(semanticsResult);

            iterations++;
        } while (changes && iterations < 100); // Limit iterations forr safety
        System.out.println(iterations + " iterations");
        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }


}
