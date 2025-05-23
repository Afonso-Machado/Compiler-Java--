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
import pt.up.fe.specs.util.SpecsCheck;

import java.util.ArrayList;
import java.util.List;

public class TypeChecking extends AnalysisVisitor {

    private String currentMethod;

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.ASSIGN_STMT, this::visitAssignStmt);
        addVisit(Kind.IF_STMT, this::visitIfStmt);
        addVisit(Kind.WHILE_STMT, this::visitWhileStmt);
        addVisit(Kind.RETURN_STMT, this::visitReturnStmt);
        addVisit(Kind.BINARY_EXPR, this::visitBinaryExpr);
        addVisit(Kind.NOT, this::visitNotExpr);
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        List<JmmNode> parameters = method.getChildren().stream()
                .filter(child -> child.getKind().equals("Parameter"))
                .toList();

        // Checking if only last argument is a VarArg
        for (int i = 0; i < parameters.size(); i++) {
            JmmNode param = parameters.get(i);

            if (param.getObject("typeNode", JmmNode.class).getBoolean("isVarArg",false)) { // Se for int[]
                if (i != parameters.size() - 1) { // Se não for o último parâmetro, erro!
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            Integer.parseInt(param.get("lineStart")),
                            Integer.parseInt(param.get("colStart")),
                            String.format("Varargs ('int...') must be the last parameter in method '%s'.", currentMethod),
                            null
                    ));
                }
            }

        }
        return null;
    }

    private Void visitMethodCall(JmmNode node,SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        String methodName = node.get("call");
        JmmNode caller = node.getChild(0);

        // Imported methods are assumed to be correct
        if (!table.getMethods().contains(methodName) || isClassReference(caller, table) || table.getImports().contains(typeUtils.getExprType(caller).getName())) {
            return null;
        }

        // Obtém os parâmetros esperados do método
        List<Symbol> expectedParams = table.getParameters(methodName);

        // Obtém os argumentos passados na chamada do método (skip no primeiro nó, que é o nome do método)
        List<JmmNode> passedArgs = node.getChildren().subList(1, node.getChildren().size());

        int expectedSize = expectedParams.size();
        boolean hasVarargs = false;

        if (expectedSize > 0) {
            // Obtém o último parâmetro da assinatura do método a partir da tabela de símbolos
            Symbol lastParam = expectedParams.getLast();
            // Verifica se este último parâmetro é varargs
            hasVarargs = Boolean.TRUE.equals(lastParam.getType().getObject("isVarArg"));
        }

        //Verify if the number of arguments passed in the same as expected
        if (hasVarargs) {
            int fixedParamCount = expectedSize - 1;
            if (passedArgs.size() < fixedParamCount) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        Integer.parseInt(node.get("lineStart")),
                        Integer.parseInt(node.get("colStart")),
                        String.format("Method '%s' expects at least %d arguments, but got %d.",
                                methodName, fixedParamCount, passedArgs.size()),
                        null
                ));
                return null;
            }
        } else {
            if (expectedSize != passedArgs.size()) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        Integer.parseInt(node.get("lineStart")),
                        Integer.parseInt(node.get("colStart")),
                        String.format("Method '%s' expects %d arguments, but got %d.",
                                methodName, expectedSize, passedArgs.size()),
                        null
                ));
                return null;
            }
        }

        //  Loop sobre passedArgs.size() para lidar corretamente com varargs
        for (int i = 0; i < passedArgs.size(); i++) {
            Type actualType =  typeUtils.getExprType(passedArgs.get(i)); //get the actual type of parameter
            System.out.println("actualType: " + actualType);
            if (hasVarargs && i >= expectedSize - 1) { //lidar com varargs
                // Check if passed argument is an int array
                if (actualType.isArray() && actualType.getName().equals("int")) {
                    if ((i == passedArgs.size() - 1) && (i == expectedSize - 1)) {
                        continue;
                    }
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            passedArgs.get(i).getLine(),
                            passedArgs.get(i).getColumn(),
                            String.format("VarArgs can't have both arrays and individual arguments nor more than one array."),
                            null
                    ));
                    return null;
                }

                // Check if passed argument is an int
                if (actualType.getName().equals("int")) {
                    continue;
                }

                addReport(Report.newError(
                        Stage.SEMANTIC,
                        passedArgs.get(i).getLine(),
                        passedArgs.get(i).getColumn(),
                        String.format("Argument %d of method '%s' has incorrect type. Expected 'int' or 'int[]', but found %s.",
                                i + 1, methodName, actualType),
                        null
                ));
            } else {
                // Argumento normal (não varargs)
                Type expectedType = expectedParams.get(i).getType();
                if (!isAssignable(expectedType, actualType, table)) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            passedArgs.get(i).getLine(),
                            passedArgs.get(i).getColumn(),
                            String.format("Argument %d of method '%s' has incorrect type. Expected %s but found %s.",
                                    i + 1, methodName, expectedType, actualType),
                            null
                    ));
                }
            }
        }

        return null;
    }
    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");
        JmmNode varRef = assignStmt.getChild(0); //left
        JmmNode expr = assignStmt.getChild(1); //right


        if (!Kind.check(varRef, Kind.VAR_REF_EXPR)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assignStmt.getLine(),
                    assignStmt.getColumn(),
                    String.format("On the left side must be a VarRefExpr, found %s",
                            varRef.getKind()),
                    null)
            );
            return null;
        }

        // If expr is imported method then type is assumed
        if (Kind.check(expr, Kind.METHOD_CALL) && !table.getMethods().contains(expr.get("call"))) {
            return null;
        }

        Type expectedType = typeUtils.getExprType(varRef);
        if (Kind.check(expr, Kind.METHOD_CALL)) {

            JmmNode caller = expr.getChild(0); // The entity calling the method

            // If method is called on an imported class
            if (isClassReference(caller, table)) {
                return null; // Assume method type
            }

            // If the caller is an object and its type is imported
            Type callerType = typeUtils.getExprType(caller);
            if (table.getImports().contains(callerType.getName())) {
                return null; // we assume its compatible with the expected type
            }
        }
        Type actualType = typeUtils.getExprType(expr);
        if (!isAssignable(expectedType, actualType, table)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assignStmt.getLine(),
                    assignStmt.getColumn(),
                    String.format("Incorrect type in assignment. Expected %s, but found %s.",
                            expectedType, actualType),
                    null)
            );
        }

        return null;
    }

    private Void visitIfStmt(JmmNode ifStmt, SymbolTable table) {
        checkBooleanCondition(ifStmt.getChild(0), ifStmt, table);
        return null;
    }

    private Void visitWhileStmt(JmmNode whileStmt, SymbolTable table) {
        checkBooleanCondition(whileStmt.getChild(0), whileStmt, table);
        return null;
    }

    private Void visitReturnStmt(JmmNode returnStmt, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");
        JmmNode expr = returnStmt.getChild(0);
        Type returnType =  typeUtils.getExprType(expr);
        Type expectedType = table.getReturnType(currentMethod);

        if (Kind.check(expr, Kind.METHOD_CALL) && !table.getMethods().contains(expr.get("call"))) {
            return null;
        }

        if (!expectedType.equals(returnType)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    returnStmt.getLine(),
                    returnStmt.getColumn(),
                    String.format("Incorrect return type. Expected %s, but found %s.",
                            expectedType, returnType),
                    null)
            );
        }

        return null;
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        JmmNode left = binaryExpr.getChild(0);
        JmmNode right = binaryExpr.getChild(1);
        String operator = binaryExpr.get("op");

        Type leftType = typeUtils.getExprType(left);
        Type rightType = typeUtils.getExprType(right);

        switch (operator) {
            case "+", "-", "*", "/":
                checkOperandTypes(binaryExpr, leftType, rightType, "int", operator);
                break;
            case "<":
                checkOperandTypes(binaryExpr, leftType, rightType, "int", operator);
                break;
            case "&&":
                checkOperandTypes(binaryExpr, leftType, rightType, "boolean", operator);
                break;
            default:
                throw new RuntimeException("Unknown binary operator: " + operator);
        }

        return null;
    }

    private void checkBooleanCondition(JmmNode condition, JmmNode stmtNode, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        Type conditionType = typeUtils.getExprType(condition);
        if (!conditionType.getName().equals("boolean")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    stmtNode.getLine(),
                    stmtNode.getColumn(),
                    "The condition must be of type boolean.",
                    null)
            );
        }
    }

    private Void visitNotExpr(JmmNode NotExpr, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        Type conditionType = typeUtils.getExprType(NotExpr.getChild(0));
        if (!conditionType.getName().equals("boolean")) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    NotExpr.getLine(),
                    NotExpr.getColumn(),
                    "The Not condition must have a child of type boolean.",
                    null)
            );
        }
        return null;
    }

    private void checkOperandTypes(JmmNode expr, Type leftType, Type rightType, String expectedType, String operator) {

        if (leftType.isArray() || rightType.isArray()) { //may need revision
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    expr.getLine(),
                    expr.getColumn(),
                    String.format("Operator '" + operator + "' cannot be applied to array types.",
                            operator, expectedType, expectedType, leftType.getName(), rightType.getName()),
                    null)
            );
        }

        if (!leftType.getName().equals(expectedType) || !rightType.getName().equals(expectedType)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    expr.getLine(),
                    expr.getColumn(),
                    String.format("Invalid operand types for '%s'. Expected (%s, %s), but found (%s, %s).",
                            operator, expectedType, expectedType, leftType.getName(), rightType.getName()),
                    null)
            );
        }
    }
    private boolean isAssignable(Type expected, Type actual, SymbolTable table) {


        List<String> not_objetcs = new ArrayList<>();
        not_objetcs.add("int");
        not_objetcs.add("boolean");
        not_objetcs.add("void");
        not_objetcs.add("String");

        // Se os tipos são exatamente iguais, são compatíveis
        if (expected.equals(actual)) return true;

        // Se são ambos importados
        if (table.getImports().contains(expected.getName()) && table.getImports().contains(actual.getName())) return true;

        //check if I am not assigning an object to a primitive type
        if(!not_objetcs.contains(actual.getName()) && not_objetcs.contains(expected.getName())) return false;

        if(getSuperClass(actual.getName(), table) != null) return true;

        if(getSuperClass(expected.getName(), table) != null) return true;

        return false;
    }

    private String getSuperClass(String className, SymbolTable table) {
        if (className.equals(table.getClassName())) {
            return table.getSuper(); // Retorna a superclasse da classe principal
        }

        // Se for uma classe importada nao se pode assumir nada!
        return null;
    }

    private boolean isClassReference(JmmNode caller, SymbolTable table) {
        // Ensure caller is a variable reference
        if (!Kind.check(caller, Kind.VAR_REF_EXPR)) {
            return false;
        }

        String callerName = caller.get("name");
        // If the caller is in the list of imports, it's a class reference
        return table.getImports().contains(callerName);
    }
}
