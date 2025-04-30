package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OllirErrorException;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;
import pt.up.fe.comp2025.ast.Kind;

import java.util.*;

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

        // Early return if optimization config is not enabled
        Map<String, String> config = semanticsResult.getConfig();
        if (!CompilerConfig.getOptimize(config)) {
            return semanticsResult;
        }

        // Apply optimizations until no more changes are possible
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
        int regAllocation = CompilerConfig.getRegisterAllocation(config);

        if (CompilerConfig.getRegisterAllocation(config) == -1) {
            return ollirResult; // Return the result without optimizations
        }
        else if(CompilerConfig.getRegisterAllocation(config) == 0) {
            regAllocation = Integer.MAX_VALUE;
        }

        ollirResult.getOllirClass().buildCFGs();
        System.out.println(ollirResult.getOllirClass().getChildren());
        try {
            ollirResult.getOllirClass().outputCFGs();
        } catch (OllirErrorException e) {
            throw new RuntimeException(e);
        }
        for (Method method : ollirResult.getOllirClass().getMethods()) {



            System.out.println("Register Allocation for method: " + method.getMethodName());
            RegisterAllocator allocator = new RegisterAllocator(method, regAllocation);
            allocator.allocate();

            System.out.println("Interference graph: " + allocator.getInterferenceGraph());
            System.out.println("Color attribution: " + allocator.getColorAssignment() + "\n");

        }




        return ollirResult;
    }

    public boolean constantProp(JmmSemanticsResult semanticsResult) {
        boolean changes = false;
        JmmNode root = semanticsResult.getRootNode();

        for (JmmNode methodNode : root.getDescendants(Kind.METHOD_DECL)) {
            // Create a map for each method's scope
            Map<String, String> constantValues = new HashMap<>();
            for (JmmNode stmt : methodNode.getChildren(Kind.STMT)) {
                changes = changes || processStatementForPropagation(stmt, constantValues);
            }
        }

        return changes;
    }

    private boolean processStatementForPropagation(JmmNode stmt, Map<String, String> constantValues) {
        boolean changes = false;

        switch (stmt.getKind()) {
            case "ScopeStmt":
                // Propagate constants to every statement inside the scope
                for (JmmNode child : stmt.getChildren()) {
                    changes = processStatementForPropagation(child, constantValues) || changes;
                }

                break;
            case "IfStmt":
                // Propagate constants to condition
                changes = replaceVariablesInExpr(stmt.getChild(0), constantValues);

                // Process then and else branches
                // Create constant maps for each branch
                Map<String, String> thenMap = new HashMap<>(constantValues);
                Map<String, String> elseMap = new HashMap<>(constantValues);

                changes = processStatementForPropagation(stmt.getChild(1), thenMap) || changes;
                changes = processStatementForPropagation(stmt.getChild(2), elseMap) || changes;

                // Maintain only the common constant values between then and else branches
                constantValues.clear();
                thenMap.keySet().stream()
                        .filter(k -> elseMap.containsKey(k) && thenMap.get(k).equals(elseMap.get(k)))
                        .forEach(k -> constantValues.put(k, thenMap.get(k)));

                break;
            case "WhileStmt":
                // Identify modified variables in the loop body
                Set<String> modifiedInLoop = new HashSet<>();

                for (JmmNode assignment : stmt.getChild(1).getDescendants(Kind.ASSIGN_STMT)) {
                    if (assignment.getChild(0).getKind().equals("VarRefExpr")) modifiedInLoop.add(assignment.getChild(0).get("name"));
                }

                // Update the constant values map
                for (String var : modifiedInLoop) {
                    constantValues.remove(var);
                }

                // Process the loop condition
                changes = replaceVariablesInExpr(stmt.getChild(0), constantValues);

                // Process the loop body with the updated constant map
                for (JmmNode child : stmt.getChild(1).getChildren()) {
                    changes = processStatementForPropagation(child, constantValues) || changes;
                }

                break;
            case "ArrayAssignStmt":
                JmmNode index = stmt.getChild(1);
                JmmNode rhs_array = stmt.getChild(2);

                changes = replaceVariablesInExpr(index, constantValues);
                changes = changes || replaceVariablesInExpr(rhs_array, constantValues);

                break;
            case "AssignStmt":
                // Handle assignment statements (var = expr)
                JmmNode lhs = stmt.getChild(0);
                JmmNode rhs = stmt.getChild(1);
                String varName = lhs.get("name");

                // First, replace any variable references in the right-hand expression
                // with their constant values from our map
                changes = replaceVariablesInExpr(rhs, constantValues);

                // Then update our constant map based on the assignment
                if (rhs.getKind().equals("IntegerLiteral") || rhs.getKind().equals("BooleanLiteral")) {
                    // If RHS is now a direct integer literal, record this as a constant
                    constantValues.put(varName, rhs.get("value"));
                } else {
                    // Otherwise, variable is no longer a constant
                    constantValues.remove(varName);
                }

                break;
            case "ReturnStmt":
                // Propagate constants to the expression
                JmmNode expression = stmt.getChild(0);
                changes = replaceVariablesInExpr(expression, constantValues);

                break;
            default:
                // This case only occurs for ExprStmt, however it is handled in a "generic" way
                for (JmmNode child : stmt.getChildren()) {
                    if (child.getKind().contains("Stmt")) { // If the child is a statement handle it as such
                        changes = processStatementForPropagation(child, constantValues) || changes;
                    } else { // If the child is an expression simply propagate constants for that expression
                        changes = replaceVariablesInExpr(child, constantValues) || changes;
                    }
                }

                break;
        }

        return changes;
    }

    private boolean replaceVariablesInExpr(JmmNode expr, Map<String, String> constantValues) {
        boolean changes = false;

        // If this is a variable reference, check if we can replace it with a constant
        if (expr.getKind().equals("VarRefExpr")) {
            String varName = expr.get("name");
            if (constantValues.containsKey(varName)) {
                // Create a new literal node with the constant value
                JmmNodeImpl constNode;

                if (constantValues.get(varName).equals("false") || constantValues.get(varName).equals("true")) {
                    constNode = new JmmNodeImpl(List.of("BooleanLiteral"));
                } else {
                    constNode = new JmmNodeImpl(List.of("IntegerLiteral"));
                }

                constNode.put("value", constantValues.get(varName));

                // Replace the variable reference with the constant in the AST
                expr.replace(constNode);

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
        if (node.getKind().equals("Parenthesized") && node.getNumChildren()==1) {
            JmmNode child = node.getChild(0);
            node.replace(child);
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

                JmmNodeImpl integerLiteral = new JmmNodeImpl(List.of("IntegerLiteral"));
                JmmNodeImpl booleanLiteral = new JmmNodeImpl(List.of("BooleanLiteral"));

                switch (node.get("op")) {
                    case "+":
                        integerLiteral.put("value", String.valueOf(leftValue + rightValue));
                        node.replace(integerLiteral);
                        break;
                    case "-":
                        integerLiteral.put("value", String.valueOf(leftValue - rightValue));
                        node.replace(integerLiteral);
                        break;
                    case "*":
                        integerLiteral.put("value", String.valueOf(leftValue * rightValue));
                        node.replace(integerLiteral);
                        break;
                    case "/":
                        if (rightValue == 0) return changes; // Skip division by zero
                        integerLiteral.put("value", String.valueOf(leftValue / rightValue));
                        node.replace(integerLiteral);
                        break;
                    case "<":
                        booleanLiteral.put("value", String.valueOf(leftValue < rightValue));
                        node.replace(booleanLiteral);
                        break;
                    default: return changes;
                }

                return true;
            }

            if (left.getKind().equals("BooleanLiteral") && right.getKind().equals("BooleanLiteral") && node.get("op").equals("&&")) {
                JmmNodeImpl booleanLiteral = new JmmNodeImpl(List.of("BooleanLiteral"));

                boolean leftValue = left.getBoolean("value", false);
                boolean rightValue = right.getBoolean("value", false);

                booleanLiteral.put("value", String.valueOf(leftValue && rightValue));
                node.replace(booleanLiteral);

                return false;
            }

        } else if (node.getKind().equals("Not"))  {
            JmmNode operand = node.getChild(0);

            // Check if operand is now a constant boolean
            if (operand.getKind().equals("BooleanLiteral")) {
                JmmNodeImpl booleanLiteral = new JmmNodeImpl(List.of("BooleanLiteral"));
                booleanLiteral.put("value", String.valueOf(!operand.getBoolean("value", false)));
                node.replace(booleanLiteral);
            }
        }

        return changes;
    }
}
