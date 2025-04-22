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

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(VAR_DECL, this::visitVarDecl);
        addVisit(IMPORT_DECL, this::visitImportDecl);
        addVisit(EXPR_STMT, this::visitExprStmt);
        addVisit(METHOD_CALL, this::visitMethodCall);
        addVisit(ARRAY_ASSIGN_STMT,this::visitArrayAssignStmt);
        addVisit(IF_STMT, this::visitIFStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);


//        setDefaultVisit(this::defaultVisit);
    }

    //TODO: Ordem de passagem do if e do while não esta correta temp estao errados e os counter tambem
    private String visitWhileStmt(JmmNode node, Void unused){
        StringBuilder code = new StringBuilder();
        int WhileCounter = node.getDescendants(WHILE_STMT).size();;
        int conditionCounter = node.getDescendants(IF_STMT).size() + WhileCounter;
        code.append(" while" + WhileCounter + ":\n");
        var condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());

        code.append("if (!.bool " + condition.getCode() + ')' +
                " goto endif" + conditionCounter + END_STMT);

        var WhileCode = node.getChild(1).getChildren().stream()
                .map(this::visit)
                .collect(Collectors.joining());
        code.append(WhileCode); //append ollir of the else
        code.append('\n');
        code.append("goto while" + WhileCounter + END_STMT);
        code.append("endif" + conditionCounter + ":\n");
        return code.toString();
    }

    //TODO::Por as labels como global variables
    private String visitIFStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        int ifCounter = node.getDescendants(IF_STMT).size();
        int conditionCounter = node.getDescendants(IF_STMT).size() + node.getDescendants(WHILE_STMT).size();

        var condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());
        code.append("if (");
        code.append(condition.getCode());
        code.append(") goto ");
        code.append("then" + ifCounter);
        code.append(END_STMT);

        var ElseCode = node.getChild(2).getChildren().stream()
                .map(this::visit)
                .collect(Collectors.joining());

        code.append(ElseCode); //append ollir of the else
        code.append("goto endif" + conditionCounter + END_STMT);
        code.append("then" + ifCounter + ":\n");
        var IFCode = node.getChild(1).getChildren().stream()
                .map(this::visit)
                .collect(Collectors.joining());
        code.append(IFCode); //append ollir of the else
        code.append("endif" + conditionCounter + ":\n");

        return code.toString();
    }

    //Ver melhor esta
    private String visitExprStmt(JmmNode node, Void unused){ //assuming it's a method call

            StringBuilder code = new StringBuilder();

            code.append(visit(node.getChild(0)));
            JmmNode className = node.getChild(0).getChild(0); //nome da classe que chama o metodo pode ser THIS
            Type typeOfClass = types.getExprType(className);

            //caso de o metood ser importado
            if (!className.getKind().equals("This") && table.getImports().contains(typeOfClass.getName())) { //when method is from an imported class
                code.append(".V");
                code.append(END_STMT);
            } else { //when method is local ou seja from the current class using this.

                Type returnType = table.getReturnType(node.getChild(0).get("call"));
                code.append(ollirTypes.toOllirType(returnType));
                code.append(END_STMT);

            }
        return code.toString();
    }
    //e esta
    private String visitMethodCall(JmmNode node, Void unused){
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
    }
    private String visitImportDecl(JmmNode node, Void unused){
        StringBuilder code = new StringBuilder();
        String packageString = node.get("packageName");
        List<String> packages = new ArrayList<>();
        for (String part : (packageString.substring(1, packageString.length() - 1)).split(",")) {
            packages.add(part.trim());
        }

        code.append(IMPORT);
        code.append(SPACE);
        int size = packages.size();

        for(String path : packages){
            size -= 1;
            code.append(path);
            if(size > 0) code.append(".");
        }
        code.append(END_STMT);
        return code.toString();
    }

    private String visitVarDecl(JmmNode node, Void unused){
        StringBuilder code = new StringBuilder();
        List<String> field_names = table.getFields().stream()
                .filter(field -> field.getName().equals(node.get("name")))
                .map(Symbol::getName)
                .toList();
        if(field_names.contains(node.get("name"))){
            code.append(FIELD);
            code.append(SPACE);
            code.append(PUBLIC);
            code.append(SPACE);
            Type thisType = types.convertType(node.getChild(0));
            String typeString = ollirTypes.toOllirType(thisType);
            var varCode = node.get("name") + typeString;
            code.append(varCode);
            code.append(END_STMT);

        }
        return code.toString();
    }

    private String visitAssignStmt(JmmNode node, Void unused) {

        var rhs = exprVisitor.visit(node.getChild(1));
        StringBuilder code = new StringBuilder();

        // code to compute the children
        code.append(rhs.getComputation()); //temp1
        //check if it is new class
        //invokespecial(tmp1.C, "<init>").V;
        if(node.getChild(1).getKind().equals("NewClass")){
            code.append(INVOKE_SPECIAL);
            code.append('(' + rhs.getCode() + ", " + '"' + "<init>" + '"' + ").V");
            code.append(END_STMT);
        }

        // code to compute self
        // statement has type of lhs
        var left = node.getChild(0);
        Type thisType = types.getExprType(left);
        String typeString = ollirTypes.toOllirType(thisType);
        var varCode = left.get("name") + typeString;


        code.append(varCode);
        code.append(SPACE);

        code.append(ASSIGN);
        code.append(typeString);
        code.append(SPACE);

        code.append(rhs.getCode());

        code.append(END_STMT);

        return code.toString();
    }


    private String visitReturn(JmmNode node, Void unused) {

        Type retType = types.getExprType(node.getChild(0));


        StringBuilder code = new StringBuilder();

        var expr = node.getNumChildren() > 0 ? exprVisitor.visit(node.getChild(0)) : OllirExprResult.EMPTY;


        code.append(expr.getComputation());
        code.append("ret");
        code.append(ollirTypes.toOllirType(retType));
        code.append(SPACE);

        code.append(expr.getCode());

        code.append(END_STMT);

        return code.toString();
    }

    private String visitArrayAssignStmt(JmmNode node, Void unused) {

        var rhs = exprVisitor.visit(node.getChild(2));

        StringBuilder code = new StringBuilder();

        // code to compute the children
        code.append(rhs.getComputation()); //temp1

        //check if it is new class
        //invokespecial(tmp1.C, "<init>").V;
        if(node.getChild(1).getKind().equals("NewClass")){
            code.append(INVOKE_SPECIAL);
            code.append('(' + rhs.getCode() + ", " + '"' + "<init>" + '"' + ").V");
            code.append(END_STMT);
        }

        // code to compute self
        // statement has type of lhs
        var left = node.getChild(0);
        Type thisType = types.getExprType(left);
        String typeString = ollirTypes.toOllirType(thisType);

        var index = exprVisitor.visit(node.getChild(1));
        code.append(index.getComputation());

        var varCode = left.get("name") + "[" + index.getCode() + "].i32";


        code.append(varCode);
        code.append(SPACE);

        code.append(ASSIGN);
        code.append(".i32");
        code.append(SPACE);

        code.append(rhs.getCode());

        code.append(END_STMT);

        return code.toString();
    }


    private String visitParam(JmmNode node, Void unused) {

        var typeCode = ollirTypes.toOllirType(node.getChild(0));
        var id = node.get("name");

        String code = id + typeCode;

        return code;
    }


    private String visitMethodDecl(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = node.getBoolean("isPublic", false);

        if (isPublic) {
            code.append("public ");
        }
        boolean isStatic = node.getBoolean("isStatic",false);
        if (isStatic){
            code.append("static ");
        }
        // name
        var name = node.get("name");
        code.append(name);

        // params
        var paramsCode = "";
        int counter = node.getChildren(PARAM).size();
        for(JmmNode param : node.getChildren(PARAM)){
            counter -= 1;
            paramsCode += visit(param);
            if(counter > 0) paramsCode += ", ";
        }
        code.append("(" + paramsCode + ")");

        // type
        // TODO: Hardcoded for int, needs to be expanded
        var retType = ollirTypes.toOllirType(node.getChild(0));
        code.append(retType);
        code.append(L_BRACKET);


        // rest of its children stmts
        var stmtsCode = node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));

        code.append(stmtsCode);
        Type returnType = TypeUtils.convertType(node.getChild(0));
        if(returnType.getName().equals("void")) {
            code.append("ret.V");
            code.append(END_STMT);
        }
        code.append(R_BRACKET);
        code.append(NL);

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


    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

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
