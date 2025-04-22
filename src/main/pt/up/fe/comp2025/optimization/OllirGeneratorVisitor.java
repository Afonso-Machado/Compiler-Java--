package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.Arrays;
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
    private static final String INVOKE_STATIC = "invokestatic";
    private static final String INVOKE_VIRTUAL = "invokevirtual";
    private static final String INVOKE_SPECIAL = "invokespecial";
    private static final String EXTENDS = "extends";
    private static final String IMPORT = "import";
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

        // Method name
        code.append(node.get("name"));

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

        return node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));
    }

    private String visitIFStmt(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        // Evaluating Condition
        var condition = exprVisitor.visit(node.getObject("cond", JmmNode.class));

        // Evaluating Then Code
        JmmNode thenNode = node.getObject("then", JmmNode.class);

        String thenCode = visit(thenNode);

        // Evaluating Else Code
        JmmNode elseNode = node.getObject("elseStmt", JmmNode.class);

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
        var condition = exprVisitor.visit(node.getObject("cond", JmmNode.class));

        // Evaluating Body Code
        JmmNode bodyNode = node.getObject("body", JmmNode.class);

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

        // Compute index expression
        OllirExprResult index = exprVisitor.visit(node.getChild(1));
        code.append(index.getComputation());

        // Compute Right Hand Side expression
        OllirExprResult rhs = exprVisitor.visit(node.getChild(2));
        code.append(rhs.getComputation());

        // Compute Array Assignment
        code.append(node.getChild(0).get("name")).append("[").append(index.getCode()).append("].i32");

        code.append(SPACE);
        code.append(ASSIGN);
        code.append(".i32");
        code.append(SPACE);

        code.append(rhs.getCode());
        code.append(END_STMT);

        return code.toString();
    }

    private String visitAssignStmt(JmmNode node, Void unused) {
        // TODO: FIELDS BEHAVE DIFFERENTLY
        StringBuilder code = new StringBuilder();

        // Compute Right Hand Side expression
        OllirExprResult rhs = exprVisitor.visit(node.getChild(1));
        code.append(rhs.getComputation());

        // Compute var ref and its type
        String typeString = ollirTypes.toOllirType(types.getExprType(node.getChild(0)));

        code.append(node.getChild(0).get("name"));
        code.append(typeString);

        code.append(SPACE);
        code.append(ASSIGN);
        code.append(typeString);
        code.append(SPACE);

        code.append(rhs.getCode());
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

    /// THE FORBIDDEN ZONE

    //e esta
    /*private String visitMethodCall(JmmNode node, Void unused){
        StringBuilder code = new StringBuilder();

        JmmNode className = node.getChild(0);
        String caller;
        Type typeOfClass = types.getExprType(className);

        //name of the thing that is calling can be this or not
        if(className.getKind().equals("This")) caller = "this";
        else caller = className.get("name");


        var paramsCode = "";
        int counter = node.getChildren().size() - 1;
        if(counter > 0) paramsCode += ", ";
        for(int i = 1; i < node.getChildren().size(); i++){
            counter -= 1;
            var param = exprVisitor.visit(node.getChild(i));
            code.append(param.getComputation());
            paramsCode += param.getCode();
            if(counter > 0) paramsCode += ", ";
        }

        //if imported and methods of the class not the object -- invokeStatic
        //method must be imported
        if(table.getImports().contains(typeOfClass.getName())){
            code.append(INVOKE_STATIC);
            paramsCode = caller + ", " + '"' + node.get("call") + '"' + paramsCode;
        }
        //invokevirtual(c1.myClass, "put", 2.i32).V;  // c1.put(2);
        else{ //Method declared on the class -- invokeVirtual
            code.append(INVOKE_VIRTUAL);
            paramsCode = caller + '.' + typeOfClass.getName() + ", " + '"' + node.get("call") + '"' + paramsCode;
        }
        code.append("(" + paramsCode + ")");
        //method of the superclass, constructors and private methods -- invokeSpecial
        //invokespecial(c1.myClass,"<init>").V;  // myClass c1 = new myClass(3);
        return code.toString();
    }*/
}
