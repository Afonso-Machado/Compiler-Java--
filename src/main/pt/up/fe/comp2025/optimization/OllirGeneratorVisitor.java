package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;
import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private static final String FIELD = ".field";
    private static final String PUBLIC = "public";
    private static final String EXTENDS = "extends";
    private static final String IMPORT = "import";
    private static final String PUTFIELD = "putfield";
    private final String END_STMT = ";\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;

    private final OllirExprGeneratorVisitor exprVisitor;

    // Variables used to ensure unique labels
    private int thenLabelCount = 0;
    private int whileLabelCount = 0;
    private int endIfLabelCount = 0;


    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(IMPORT_DECL, this::visitImportDecl);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(VAR_DECL, this::visitVarDecl);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(SCOPE_STMT, this::visitScopeStmt);
        addVisit(IF_STMT, this::visitIFStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(EXPR_STMT, this::visitExprStmt);
        addVisit(ARRAY_ASSIGN_STMT,this::visitArrayAssignStmt);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(RETURN_STMT, this::visitReturn);

        setDefaultVisit(this::defaultVisit);
    }

    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }

    private String visitImportDecl(JmmNode node, Void unused){

        StringBuilder code = new StringBuilder();

        code.append(IMPORT);
        code.append(SPACE);

        String packageString = node.get("packageName");

        // Remove [ ] and spaces from package string and split them
        String[] parts = packageString.replaceAll("[\\[\\] ]", "").split(",");

        // Join the parts using a dot
        String importName = String.join(".", parts);

        code.append(importName);
        code.append(END_STMT);

        return code.toString();
    }

    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(table.getClassName());

        if(node.hasAttribute("superName")){
            code.append(SPACE);
            code.append(EXTENDS);
            code.append(SPACE);
            code.append(node.get("superName"));
            code.append(SPACE);
        }

        code.append(L_BRACKET);
        code.append(NL);

        for (var field : node.getChildren(VAR_DECL)){
            var result = visit(field);
            code.append(result);
        }

        code.append(NL);
        code.append(buildConstructor());
        code.append(NL);

        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(R_BRACKET);

        return code.toString();
    }

    private String buildConstructor() {

        return """
                .construct %s().V {
                    invokespecial(this, "<init>").V;
                }
                """.formatted(table.getClassName());
    }

    private String visitVarDecl(JmmNode node, Void unused){

        StringBuilder code = new StringBuilder();

        // Get every field variable
        List<String> field_names = table.getFields().stream()
                .map(Symbol::getName).toList();

        if(field_names.contains(node.get("name"))){
            code.append(FIELD);
            code.append(SPACE);
            code.append(PUBLIC);
            code.append(SPACE);

            String typeString = ollirTypes.toOllirType(node.getChild(0));

            code.append(node.get("name"));
            code.append(typeString);
            code.append(END_STMT);
        }

        return code.toString();
    }

    private String visitMethodDecl(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(".method ");

        // Method qualifiers
        if (node.getBoolean("isPublic", false))
            code.append("public ");

        if (node.getBoolean("isStatic",false))
            code.append("static ");

        boolean isVarArg = false;
        List<JmmNode> params = node.getChildren(PARAM);
        if (!params.isEmpty()) {
            JmmNode lastParam = params.getLast();
            JmmNode typeNode = lastParam.getObject("typeNode", JmmNode.class);
            isVarArg = typeNode.getBoolean("isVarArg", false);
        }

        if (isVarArg) {
            code.append("varargs ");
        }


        // Method name (aspas se o nome for varargs, senão crasha num teste da semantica)
        String methodName = node.get("name");
        if (methodName.equals("varargs")) {
            code.append("\"").append(methodName).append("\"");
        } else {
            code.append(methodName);
        }

        // Method params
        String paramsCode = node.getChildren(PARAM).stream()
                .map(this::visit)
                .collect(Collectors.joining(", "));

        code.append("(");
        code.append(paramsCode);
        code.append(")");

        // Method Type
        var retType = ollirTypes.toOllirType(node.getChild(0));
        code.append(retType);
        code.append(L_BRACKET);

        // Method Statements
        var stmtsCode = node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));

        code.append(stmtsCode);

        // Add a return void statement for methods that return void
        Type returnType = TypeUtils.convertType(node.getChild(0));
        if(returnType.getName().equals("void")) {
            code.append("ret.V");
            code.append(END_STMT);
        }

        code.append(R_BRACKET);
        code.append(NL);

        return code.toString();
    }

    private String visitParam(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(node.get("name"));

        var typeCode = ollirTypes.toOllirType(node.getChild(0));

        code.append(typeCode);

        return code.toString();
    }

    private String visitScopeStmt(JmmNode node, Void unused) {

        return String.join("", node.getChildren(STMT).stream().map(this::visit).toList());
    }

    private String visitIFStmt(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        // Evaluating Condition
        var condition = exprVisitor.visit(node.getChild(0));

        // Evaluating Then Code
        JmmNode thenNode = node.getChild(1);

        String thenCode = visit(thenNode);

        // Evaluating Else Code
        JmmNode elseNode = node.getChild(2);

        String elseCode = visit(elseNode);

        // If Code
        code.append(condition.getComputation());
        code.append("if (").append(condition.getCode()).append(") goto ").append("then").append(thenLabelCount);
        code.append(END_STMT);

        // Else Code
        code.append(elseCode);
        code.append("goto endif").append(endIfLabelCount);
        code.append(END_STMT);

        // Then Code
        code.append("then").append(thenLabelCount).append(":\n");
        code.append(thenCode);
        code.append("endif").append(endIfLabelCount).append(":\n");

        // Advance Label Counters
        thenLabelCount += 1;
        endIfLabelCount += 1;

        return code.toString();
    }

    private String visitWhileStmt(JmmNode node, Void unused){

        StringBuilder code = new StringBuilder();

        // Evaluating Condition
        var condition = exprVisitor.visit(node.getChild(0));

        // Evaluating Body Code
        JmmNode bodyNode = node.getChild(1);

        String bodyCode = visit(bodyNode);

        // Condition Code
        code.append(" while").append(whileLabelCount).append(":\n");
        code.append(condition.getComputation());
        code.append("if (!.bool ").append(condition.getCode()).append(')').append(" goto endif").append(endIfLabelCount);
        code.append(END_STMT);

        // Body Code
        code.append(bodyCode).append('\n');
        code.append("goto while").append(whileLabelCount).append(END_STMT);
        code.append("endif").append(endIfLabelCount).append(":\n");

        // Advance Label Counters
        whileLabelCount += 1;
        endIfLabelCount += 1;

        return code.toString();
    }

    private String visitExprStmt(JmmNode node, Void unused){

        return exprVisitor.visit(node.getChild(0)).getComputation();
    }

    private String visitArrayAssignStmt(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        JmmNode indexNode = node.getChild(1);

        // Compute Right Hand Side expression
        OllirExprResult rhs = exprVisitor.visit(node.getChild(2));
        code.append(rhs.getComputation());

        // If the index is an IntegerLiteral it can be handled without the use of temporaries
        if (Kind.check(indexNode, INTEGER_LITERAL)) {
            code.append(node.getChild(0).get("name")).append("[").append(indexNode.get("value")).append(".i32].i32");
        } else {
            // Compute index expression
            OllirExprResult index = exprVisitor.visit(indexNode);
            code.append(index.getComputation());

            // Compute Array Assignment
            code.append(node.getChild(0).get("name")).append("[").append(index.getCode()).append("].i32");
        }

        code.append(SPACE);
        code.append(ASSIGN);
        code.append(".i32");
        code.append(SPACE);

        code.append(rhs.getCode());
        code.append(END_STMT);

        return code.toString();
    }

    private String visitAssignStmt(JmmNode node, Void unused) {


        StringBuilder code = new StringBuilder();
        String currentMethod = node.getAncestor(METHOD_DECL).get().get("name");

        // Get every field variable
        List<String> field_names = table.getFields().stream()
                .map(Symbol::getName).toList();

        // Get every local variable
        List<String> localVariables = table.getLocalVariables(currentMethod).stream()
                .map(Symbol::getName).toList();

        // Get every parameter
        List<String> parameters = table.getParameters(currentMethod).stream()
                .map(Symbol::getName).toList();


        JmmNode rhsNode = node.getChild(1);

        // check if both operands of RHS of an assign are either constants or variables, in order to not create a temp
        if(rhsNode.getKind().equals("BinaryExpr")
                && ((rhsNode.getChild(0).getKind().equals("VarRefExpr") && !field_names.contains(rhsNode.getChild(0).get("name"))) || rhsNode.getChild(0).getKind().equals("IntegerLiteral"))
                && ((rhsNode.getChild(1).getKind().equals("VarRefExpr") && !field_names.contains(rhsNode.getChild(1).get("name"))) || rhsNode.getChild(1).getKind().equals("IntegerLiteral"))
        ) {

            Type resType = types.getExprType(rhsNode);
            String resOllirType = ollirTypes.toOllirType(resType);
            OllirExprResult lhs = exprVisitor.visit(rhsNode.getChild(0));
            OllirExprResult rhs = exprVisitor.visit(rhsNode.getChild(1));

            String typeString = ollirTypes.toOllirType(types.getExprType(rhsNode));
            code.append(node.getChild(0).get("name"));
            code.append(typeString);

            // Assignment Code
            code.append(SPACE);
            code.append(ASSIGN).append(resOllirType);
            code.append(SPACE);

            code.append(lhs.getCode()).append(SPACE);
            code.append(rhsNode.get("op")).append(resOllirType).append(SPACE);
            code.append(rhs.getCode()).append(END_STMT);

            return code.toString();
        }

        // Compute Right Hand Side expression
        OllirExprResult rhs = exprVisitor.visit(node.getChild(1));
        code.append(rhs.getComputation());

        String typeString = ollirTypes.toOllirType(types.getExprType(node.getChild(0)));

        // Check if var ref expression is a field or not
        String varName = node.getChild(0).get("name");

        if(field_names.contains(varName) && !localVariables.contains(varName) && !parameters.contains(varName)) {
            code.append(PUTFIELD);
            code.append("(this, ").append(node.getChild(0).get("name")).append(typeString).append(", ");
            code.append(rhs.getCode()).append(").V");
        } else{
            // Compute var ref and its type
            code.append(node.getChild(0).get("name"));
            code.append(typeString);

            code.append(SPACE);
            code.append(ASSIGN);
            code.append(typeString);
            code.append(SPACE);

            code.append(rhs.getCode());
        }

        code.append(END_STMT);

        return code.toString();
    }

    private String visitReturn(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        // Get return type
        Type retType = types.getExprType(node.getChild(0));

        // Compute expression
        OllirExprResult expr = node.getNumChildren() > 0 ? exprVisitor.visit(node.getChild(0)) : OllirExprResult.EMPTY;
        code.append(expr.getComputation());

        // Compute Return statement
        code.append("ret");
        code.append(ollirTypes.toOllirType(retType));

        code.append(SPACE);
        code.append(expr.getCode());
        code.append(END_STMT);

        return code.toString();
    }

    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
    private String defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return "";
    }
}
