package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;
import pt.up.fe.comp2025.ast.Kind;

import java.util.*;
import java.util.stream.Collectors;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {

        Map<String, String> config = semanticsResult.getConfig();
        if (!CompilerConfig.getOptimize(config)) {
            return semanticsResult; // Return the result without optimizations
        }
        boolean changes = false;

        do {
            changes = constantProp(semanticsResult);
            changes = changes || constantFolding(semanticsResult);
        } while (changes);

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {
        Map<String, String> config = ollirResult.getConfig();
        if (!CompilerConfig.getOptimize(config)) {
            return ollirResult; // Return the result without optimizations
        }
        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }

    public boolean constantProp(JmmSemanticsResult semanticsResult) {
        boolean changes = false;
        JmmNode root = semanticsResult.getRootNode();

        for (JmmNode methodNode : root.getDescendants(Kind.METHOD_DECL)) {
            // Create a map for each method's scope
            Map<String, String> constantValues = new HashMap<>();
            for (JmmNode stmt : methodNode.getDescendants(Kind.STMT)) {
                changes = changes || processStatementForPropagation(stmt, constantValues);

            }
        }

        return changes;
    }

    private boolean processStatementForPropagation(JmmNode stmt, Map<String, String> constantValues) {
        boolean changes = false;

        switch (stmt.getKind()) {
            case "AssignStmt":
                // Handle assignment statements (var = expr)
                if(!stmt.getParent().getKind().equals("IfStmt") && !stmt.getParent().getKind().equals("WhileStmt")) {
                    JmmNode lhs = stmt.getChild(0);
                    JmmNode rhs = stmt.getChild(1);
                    String varName = lhs.get("name");

                    // First, replace any variable references in the right-hand expression
                    // with their constant values from our map
                    changes = replaceVariablesInExpr(rhs, constantValues);

                    // Then update our constant map based on the assignment
                    if (rhs.getKind().equals("IntegerLiteral")) {
                        // If RHS is now a direct integer literal, record this as a constant
                        constantValues.put(varName, rhs.get("value"));
                    } else {
                        // Otherwise, variable is no longer a constant
                        constantValues.remove(varName);
                    }
                }
                break;
            case "ReturnStmt":
                //do constant propagation of the
                JmmNode condition = stmt.getChild(0);
                changes = replaceVariablesInExpr(condition, constantValues);
                break;
            case "WhileStmt":
                // Identify modified variables in the loop body
                Set<String> modifiedInLoop = new HashSet<>();
                findModifiedVariables(stmt.getChild(1), modifiedInLoop);

                // Copy the current constant values to a new map for the loop
                Map<String, String> loopConstants = new HashMap<>(constantValues);

                // Remove modified variables from the loop constants
                for (String var : modifiedInLoop) {
                    loopConstants.remove(var);
                }

                // Process the loop condition
                changes = replaceVariablesInExpr(stmt.getChild(0), loopConstants);

                // Process the loop body with the updated constant map
                for (JmmNode child : stmt.getChild(1).getChildren()) {
                    changes = processStatementForPropagation(child, loopConstants) || changes;
                }

                // Update the original constant values map
                for (String var : modifiedInLoop) {
                    constantValues.remove(var);
                }
                break;

            case "IfStmt":
                // Process condition
                changes = replaceVariablesInExpr(stmt.getChild(0), constantValues);

                // Process then and else branches
                Map<String, String> thenMap = new HashMap<>(constantValues);
                Map<String, String> elseMap = new HashMap<>(constantValues);

                processStatementForPropagation(stmt.getChild(1), thenMap);
                processStatementForPropagation(stmt.getChild(2), elseMap);

                // Maintain only the common constant values between then and else branches
                constantValues.keySet().retainAll(
                        thenMap.keySet().stream()
                                .filter(k -> elseMap.containsKey(k) && thenMap.get(k).equals(elseMap.get(k)))
                                .collect(Collectors.toSet())
                );
                break;

            case "ArrayAssignStmt":
                if(!stmt.getParent().getKind().equals("IfStmt") && !stmt.getParent().getKind().equals("WhileStmt")) {
                    JmmNode index = stmt.getChild(1);
                    JmmNode rhs_array = stmt.getChild(2);

                    changes = replaceVariablesInExpr(index, constantValues);
                    changes = changes || replaceVariablesInExpr(rhs_array, constantValues);

                }
                break;
            case "ScopeStmt":
                for (JmmNode child : stmt.getChildren()) {
                    changes = processStatementForPropagation(child, constantValues) || changes;
                }
                break;

            default:

                for (JmmNode child : stmt.getChildren()) {
                    if (child.getKind().contains("Stmt")) { // if the child is a statement
                        changes = processStatementForPropagation(child, constantValues) || changes;
                    } else { // if the child is an expression
                        changes = replaceVariablesInExpr(child, constantValues) || changes;
                    }
                }
                break;
        }

        return changes;
    }

    // to find modified variables in the loop body
    private void findModifiedVariables(JmmNode node, Set<String> modifiedVars) {
        if (node.getKind().equals("AssignStmt") &&
                node.getChild(0).getKind().equals("VarRefExpr")) {
            modifiedVars.add(node.getChild(0).get("name"));
        }

        // Search in children
        for (JmmNode child : node.getChildren()) {
            findModifiedVariables(child, modifiedVars);
        }
    }

    private boolean replaceVariablesInExpr(JmmNode expr, Map<String, String> constantValues) {
        boolean changes = false;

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
            changes = changes || replaceVariablesInExpr(expr.getChild(i), constantValues);
        }

        return changes;
    }

    public boolean constantFolding(JmmSemanticsResult semanticsResult) {
        boolean changes = false;
        JmmNode root = semanticsResult.getRootNode();

        // For each method, process all statements in order
        for (JmmNode methodNode : root.getDescendants(Kind.METHOD_DECL)) {
            for (JmmNode stmt : methodNode.getChildren(Kind.STMT)) {
                //System.out.println(stmt);
                // For each statement, try to fold constant expressions
                changes = changes || foldConstantsInStatement(stmt);
            }
        }
        return changes;
    }

    private boolean foldConstantsInStatement(JmmNode node) {
        boolean changes = false;

        // First fold in children (bottom-up traversal)
        // We need to start at the leaves of the expression tree
        // because we want to fold the innermost expressions first
        for (int i = 0; i < node.getNumChildren(); i++) {
            changes = changes || foldConstantsInStatement(node.getChild(i)); //Iterações a mais!!!!!
        }

        // Handle parentheses by "unwrapping" them
        if (node.getKind().equals("Parenthesized") && node.getNumChildren()==1 && node.getChild(0).getKind().equals("IntegerLiteral")) {
            JmmNode child = node.getChild(0);
            node.getParent().add(child, node.getIndexOfSelf());
            node.delete();
            return true;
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
                return true;
            }
        }

        return changes;
    }
}
