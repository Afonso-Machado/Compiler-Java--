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
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = method.get("name");
        return null;
    }

    private Void visitAssignStmt(JmmNode assignStmt, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        JmmNode varRef = assignStmt.getChild(0);
        JmmNode expr = assignStmt.getChild(1);

        Type expectedType = getVariableType(varRef, table);


        Type actualType = TypeUtils.getExprType(expr);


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

        Type leftType = Kind.check(left, Kind.INTEGER_LITERAL, Kind.BOOLEAN_LITERAL)
                ? TypeUtils.getExprType(left)
                : getVariableType(left, table);

        Type rightType = Kind.check(right, Kind.INTEGER_LITERAL, Kind.BOOLEAN_LITERAL)
                ? TypeUtils.getExprType(right)
                : getVariableType(right, table);
        System.out.println(leftType);
        System.out.println(rightType);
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

        // Se ambos forem objetos (não primitivos), verificar herança
        if (!expected.isArray() && !actual.isArray()) {
            String expectedClass = expected.getName();
            System.out.println(expectedClass);
            String actualClass = actual.getName();
            System.out.println(actualClass);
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
}
