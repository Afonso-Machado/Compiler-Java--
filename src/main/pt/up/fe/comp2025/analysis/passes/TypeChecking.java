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
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;
import pt.up.fe.specs.util.SpecsCheck;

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
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        List<JmmNode> parameters = method.getChildren().stream()
                .filter(child -> child.getKind().equals("Parameter"))
                .toList();
        for (int i = 0; i < parameters.size(); i++) {
            JmmNode param = parameters.get(i);

            if (isVarargsParameter(param,table,currentMethod)) { // Se for int[]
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
        String methodName = node.get("call");
        JmmNode caller = node.getChild(0);
        Type callerType = Kind.VAR_REF_EXPR.check(caller)  ? getVariableType(caller, table) : TypeUtils.getExprType(caller);
        // Se for uma classe importada, assume o tipo e não dá erro
        if (isImportedType(callerType, table) || extendsImportedType(callerType, table)) {
            return null;
        }
        if (!table.getMethods().contains(methodName) ) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "Method '" + methodName + "' not declared in the class.",
                    null
            ));
        }
        // Obtém os parâmetros esperados do método
        List<Symbol> expectedParams = table.getParameters(methodName);

        // Check if expectedParams is null
        if (expectedParams == null) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    "Method '" + methodName + "' not declared in the class.",
                    null
            ));
            return null;
        }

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
            Type actualType = Kind.VAR_REF_EXPR.check(passedArgs.get(i)) ?
                    getVariableType(passedArgs.get(i), table) : TypeUtils.getExprType(passedArgs.get(i));

            if (hasVarargs && i >= expectedSize - 1) {
                //  Argumentos na posição do varargs: aceitamos `int[]` ou múltiplos `int`
                if (!(actualType.isArray() && actualType.getName().equals("int")) && !actualType.getName().equals("int")) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            passedArgs.get(i).getLine(),
                            passedArgs.get(i).getColumn(),
                            String.format("Argument %d of method '%s' has incorrect type. Expected 'int' or 'int[]', but found %s.",
                                    i + 1, methodName, actualType.getName()),
                            null
                    ));
                }
            } else {
                // Argumento normal (não varargs)
                Type expectedType = expectedParams.get(i).getType();
                if (!isAssignable(expectedType, actualType, table)) {
                    addReport(Report.newError(
                            Stage.SEMANTIC,
                            passedArgs.get(i).getLine(),
                            passedArgs.get(i).getColumn(),
                            String.format("Argument %d of method '%s' has incorrect type. Expected %s but found %s.",
                                    i + 1, methodName, expectedType.getName(), actualType.getName()),
                            null
                    ));
                }
            }
        }

        return null;
    }
    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        JmmNode varRef = assignStmt.getChild(0);
        JmmNode expr = assignStmt.getChild(1);
        Type expectedType = getVariableType(varRef, table);

        Type actualType = Kind.VAR_REF_EXPR.check(expr) ? getVariableType(expr, table) : TypeUtils.getExprType(expr);


        if (isImportedType(expectedType, table) && isImportedType(actualType, table)) {
            // Allow assignment between imported types
            return null;
        }

        if (!isAssignable(expectedType, actualType, table)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    assignStmt.getLine(),
                    assignStmt.getColumn(),
                    String.format("Incorrect type in assignment. Expected %s, but found %s.",
                            expectedType.getName(), actualType.getName()),
                    null)
            );
        }

        return null;
    }

    private Void visitIfStmt(JmmNode ifStmt, SymbolTable table) {
        checkBooleanCondition(ifStmt.getChild(0), ifStmt);
        return null;
    }

    private Void visitWhileStmt(JmmNode whileStmt, SymbolTable table) {
        checkBooleanCondition(whileStmt.getChild(0), whileStmt);
        return null;
    }

    private Void visitReturnStmt(JmmNode returnStmt, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        JmmNode expr = returnStmt.getChild(0);
        Type returnType = Kind.VAR_REF_EXPR.check(expr) ? getVariableType(expr, table) : TypeUtils.getExprType(expr);
        Type expectedType = table.getReturnType(currentMethod);

        if (!expectedType.equals(returnType)) {
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    returnStmt.getLine(),
                    returnStmt.getColumn(),
                    String.format("Incorrect return type. Expected %s, but found %s.",
                            expectedType.getName(), returnType.getName()),
                    null)
            );
        }

        return null;
    }

    private Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {
        JmmNode left = binaryExpr.getChild(0);
        JmmNode right = binaryExpr.getChild(1);
        String operator = binaryExpr.get("op");

        Type leftType = Kind.VAR_REF_EXPR.check(left)
                ? getVariableType(left, table)
                : TypeUtils.getExprType(left);

        Type rightType = Kind.VAR_REF_EXPR.check(right)
                ? getVariableType(right, table)
                : TypeUtils.getExprType(right);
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
    private Type getVariableType(JmmNode varRef, SymbolTable table) {
        if (!(table instanceof JmmSymbolTable jmmTable)) {
            throw new RuntimeException("Expected JmmSymbolTable, but got " + table.getClass().getSimpleName());
        }

        return jmmTable.getVariableType(varRef.get("name"), currentMethod);
    }
    private void checkBooleanCondition(JmmNode condition, JmmNode stmtNode) {
        Type conditionType = TypeUtils.getExprType(condition);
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
        // Se os tipos são exatamente iguais, são compatíveis
        if (expected.equals(actual)) return true;

        // Se ambos forem objetos, verificar herança
        if (!expected.isArray() && !actual.isArray()) {
            String expectedClass = expected.getName();
            String actualClass = actual.getName();
            // Percorrer a cadeia de herança para ver se `actual` é uma subclasse de `expected`
            while (actualClass != null && !actualClass.equals(expectedClass)) {
                actualClass = getSuperClass(actualClass, table);
            }

            // Se encontrou uma correspondência na hierarquia de classes, é atribuível
            return expectedClass.equals(actualClass);
        }

        return false;
    }

    private String getSuperClass(String className, SymbolTable table) {
        if (className.equals(table.getClassName())) {
            return table.getSuper(); // Retorna a superclasse da classe principal
        }

        // Se for uma classe importada, presumimos que pode herdar (pode-se melhorar)
        return null;
    }


    private boolean isImportedType(Type type, SymbolTable table) {
        return table.getImports().contains(type.getName());
    }

    private boolean extendsImportedType(Type type, SymbolTable table) {
        String className = type.getName();

        while (className != null) {
            if (table.getImports().contains(className)) {
                return true;
            }
            className = getSuperClass(className, table);
        }

        return false;
    }


}
