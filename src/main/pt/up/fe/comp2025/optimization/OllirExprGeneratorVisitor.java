package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.awt.desktop.SystemSleepEvent;
import java.util.List;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private static final String INVOKE_STATIC = "invokestatic";
    private static final String INVOKE_VIRTUAL = "invokevirtual";
    private static final String INVOKE_SPECIAL = "invokespecial";
    private static final String ARRAY_LENGTH = "arraylength";
    private static final String GETFIELD = "getfield";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;

    // Variables used to ensure unique labels
    private int thenLabelCount = 0;
    private int endIfLabelCount = 0;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(PARENTHESIZED, this::visitParenthesized);
        addVisit(ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(NEW_CLASS, this::visitNewClass);
        addVisit(NEW_ARRAY, this::visitNewArray);
        addVisit(METHOD_CALL, this::visitMethodCall);
        addVisit(ARRAY_LENGTH, this::visitArrayLength);
        addVisit(NOT, this::visitNot);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(ARRAY_LITERAL, this::visitArrayLiteral);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_LITERAL, this::visitBoolean);
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(THIS, this::visitThis);

        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitParenthesized(JmmNode node, Void unused) {
        // Compute Expression
        OllirExprResult expression = visit(node.getChild(0));

        return new OllirExprResult(expression.getCode(), expression.getComputation());
    }

    private OllirExprResult visitArrayAccess(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // Code to compute Index Expression
        OllirExprResult indexExpression = visit(node.getChild(1));
        computation.append(indexExpression.getComputation());

        // Create new temp to store the array access result
        Type arrayType = types.getExprType(node);
        String arrayOllirType = ollirTypes.toOllirType(arrayType);

        String code = ollirTypes.nextTemp() + arrayOllirType;
        computation.append(code);

        // Assignment Code
        computation.append(SPACE).append(ASSIGN).append(arrayOllirType).append(SPACE);

        // Array Access code
        Type varType = types.getExprType(node.getChild(0));
        String varOllirType = ollirTypes.toOllirType(varType);

        computation.append(node.getChild(0).get("name")).append(varOllirType);
        computation.append('[').append(indexExpression.getCode()).append(']');
        computation.append(arrayOllirType).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitNewClass(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // Create new temp to store the new Object
        Type objectType = types.getExprType(node);
        String objectOllirType = ollirTypes.toOllirType(objectType);

        String code = ollirTypes.nextTemp() + objectOllirType;
        computation.append(code);

        // Object Assignment Code
        computation.append(SPACE);
        computation.append(ASSIGN).append(objectOllirType);
        computation.append(SPACE);

        // Object Creation Code
        computation.append("new(").append(node.get("name")).append(")").append(objectOllirType).append(END_STMT);
        computation.append(INVOKE_SPECIAL).append('(').append(code).append(", \"<init>\").V").append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitNewArray(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // Code to compute inner expression
        OllirExprResult innerExpression = visit(node.getChild(0));
        computation.append(innerExpression.getComputation());

        // Create new temp to store the new Object
        Type arrayType = types.getExprType(node);
        String arrayOllirType = ollirTypes.toOllirType(arrayType);

        String code = ollirTypes.nextTemp() + arrayOllirType;
        computation.append(code);

        // Assignment Code
        computation.append(SPACE);
        computation.append(ASSIGN).append(arrayOllirType);
        computation.append(SPACE);

        // New Array Code
        computation.append("new(array, ").append(innerExpression.getCode()).append(")")
                .append(arrayOllirType).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitMethodCall(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();
        String caller = node.getChild(0).hasAttribute("name") ? node.getChild(0).get("name") : "this"; //caller may be this so if it is different change this
        String current_method = node.getAncestor(METHOD_DECL).get().get("name");
        // TODO: Support Method Arguments
        List<String> field_names = table.getFields().stream()
                .map(Symbol::getName).toList();

        List<String> local_names = table.getLocalVariables(current_method).stream()
                .map(Symbol::getName).toList();

        JmmNode callerNode = node.getChild(0);
        OllirExprResult callerExpr = visit(callerNode); //only necessary for invoke virtual
        if(field_names.contains(caller) || local_names.contains(caller) || caller.equals("this") || callerNode.getKind().equals("NewClass")) //if it is an object
        {
            computation.append(callerExpr.getComputation()); //computation of the caller
        }



        String methodName = node.get("call");
        boolean isVarargs = false;
        int varargPosition = -1;

        // check if the method is varargs
        if (caller.equals("this") || caller.equals(table.getClassName())) { // too see if its a method of the class
            for (String method : table.getMethods()) {
                if (method.equals(methodName)) {
                    List<Symbol> parameters = table.getParameters(method);
                    if (!parameters.isEmpty()) {
                        Symbol lastParam = parameters.getLast();
                        isVarargs = Boolean.TRUE.equals(lastParam.getType().getObject("isVarArg"));
                        varargPosition = parameters.size() - 1;
                    }
                    break;
                }
            }
        }


        //code for parameters
        var paramsCode = "";
        // Se for varargs e tiver argumentos suficientes
        if (isVarargs && node.getNumChildren() > varargPosition + 1) {


            // Process params before varargs, since varargs is always last one
            for (int i = 1; i <= varargPosition; i++) {
                OllirExprResult param = visit(node.getChild(i));
                computation.append(param.getComputation());

                if (i == 1) paramsCode += ", ";
                paramsCode += param.getCode();
                if (i < varargPosition) paramsCode += ", ";
            }

            // Creating the array for varargs
            int varargCount = node.getNumChildren() - varargPosition - 1;

            // get type of first argument to use as array type
            JmmNode firstVarargArg = node.getChild(varargPosition + 1);
            Type elementType = types.getExprType(firstVarargArg);
            String elementTypeStr = ollirTypes.toOllirType(elementType);
            String arrayType = ".array" + elementTypeStr;

            String arrayTempName = ollirTypes.nextTemp();
            String arrayTemp = arrayTempName + arrayType;

            computation.append(arrayTemp);
            computation.append(SPACE);
            computation.append(ASSIGN).append(arrayType);
            computation.append(SPACE);
            computation.append("new(array, ");
            computation.append(varargCount).append(".i32)").append(arrayType);
            computation.append(END_STMT);

            // Fill the array witht he varargs
            for (int i = 0; i < varargCount; i++) {
                JmmNode argNode = node.getChild(i + varargPosition + 1);
                OllirExprResult param = visit(argNode);
                computation.append(param.getComputation());
                computation.append(arrayTempName).append("[").append(i).append(".i32]");
                computation.append(elementTypeStr);
                computation.append(SPACE);
                computation.append(ASSIGN).append(elementTypeStr);
                computation.append(SPACE);
                computation.append(param.getCode());
                computation.append(END_STMT);
            }


            paramsCode += ", ";

            paramsCode += arrayTemp;
        } else {
            int counter = node.getChildren().size() - 1; //number of parameters
            if (counter > 0) paramsCode += ", ";
            for (int i = 1; i < node.getChildren().size(); i++) {
                counter -= 1;
                var param = visit(node.getChild(i));
                computation.append(param.getComputation());
                paramsCode += param.getCode();
                if (counter > 0) paramsCode += ", ";
            }
        }

        Type type;
        JmmNode parent = node.getParent();
        if(parent.getKind().equals("AssignStmt") && parent.getChild(1) == node){
            type = types.getExprType(parent.getChild(0)); // for assigns, get the type of the lhs, all the necessary checks regarding the return types were already done on semantic analysis
        } else {
            type = types.getExprType(node);
        }

        String ollirType = ollirTypes.toOllirType(type); //Type of the method call
        String code = ollirTypes.nextTemp() + ollirType;

        boolean isStandaloneCall = node.getParent().getKind().equals("ExprStmt");
        if(!isStandaloneCall) {
            computation.append(code).append(SPACE)
                    .append(ASSIGN).append(ollirType).append(SPACE);
        }

        if(methodName.equals("main")){ //only static method we can declare
            computation.append(INVOKE_STATIC);
            computation.append('(' + table.getClassName() + ", " + '"' + node.get("call") + '"' + paramsCode + ")" + ollirType);
        }
        else if(field_names.contains(caller) || local_names.contains(caller) || caller.equals("this")){ //if it is an object
            computation.append(INVOKE_VIRTUAL);
            computation.append('(' + callerExpr.getCode() + ", " + '"' + node.get("call") + '"' + paramsCode + ")" + ollirType);
        }
        else if(table.getImports().contains(caller)){ // if the class is imported
            computation.append(INVOKE_STATIC);
            computation.append('(' + caller + ", " + '"' + node.get("call") + '"' + paramsCode + ")" + ollirType);
        } else if (callerNode.getKind().equals("NewClass")) { //if the caller is a new class
            computation.append(INVOKE_VIRTUAL);
            computation.append('(' + callerExpr.getCode() + ", " + '"' + node.get("call") + '"' + paramsCode + ")" + ollirType);
        }
        else{ //fallback on static
            computation.append(INVOKE_STATIC);
            computation.append('(' + caller + ", " + '"' + node.get("call") + '"' + paramsCode + ")" + ollirType);
        }


        computation.append(END_STMT);

        return new OllirExprResult(code, computation);
        /*
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        JmmNode className = node.getChild(0);
        String caller;
        Type typeOfClass = types.getExprType(className);

        //name of the thing that is calling can be this or not
        if(className.getKind().equals("This")) caller = "this";
        else caller = className.get("name");

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE);

        var paramsCode = "";
        int counter = node.getChildren().size() - 1;
        if(counter > 0) paramsCode += ", ";
        for(int i = 1; i < node.getChildren().size(); i++){
            counter -= 1;
            var param = visit(node.getChild(i));
            computation.append(param.getComputation());
            paramsCode += param.getCode();
            if(counter > 0) paramsCode += ", ";
        }

        //if imported and methods of the class not the object -- invokeStatic
        //method must be imported
        if(table.getImports().contains(typeOfClass.getName())){
            computation.append("invokestatic");
            paramsCode = caller + ", " + '"' + node.get("call") + '"' + paramsCode;
        }
        //invokevirtual(c1.myClass, "put", 2.i32).V;  // c1.put(2);
        else{ //Method declared on the class -- invokeVirtual
            computation.append("invokevirtual");
            paramsCode = caller + '.' + typeOfClass.getName() + ", " + '"' + node.get("call") + '"' + paramsCode;
        }
        computation.append("(" + paramsCode + ")");
        computation.append(resOllirType).append(END_STMT);

        return new OllirExprResult(code, computation);*/
    }

    private OllirExprResult visitArrayLength(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // Code to compute expression
        OllirExprResult expression = visit(node.getChild(0));
        computation.append(expression.getComputation());

        // Create new temp to store the result
        Type lengthType = types.getExprType(node);
        String lengthOllirType = ollirTypes.toOllirType(lengthType);

        String code = ollirTypes.nextTemp() + lengthOllirType;
        computation.append(code);

        // Assignment Code
        computation.append(SPACE);
        computation.append(ASSIGN).append(lengthOllirType);
        computation.append(SPACE);

        // Array Length Property Code
        computation.append(ARRAY_LENGTH).append('(').append(expression.getCode()).append(')')
                .append(lengthOllirType).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitNot(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // Code to compute expression
        OllirExprResult expression = visit(node.getChild(0));
        computation.append(expression.getComputation());

        // Create new temp to store the result
        Type notType = types.getExprType(node);
        String notOllirType = ollirTypes.toOllirType(notType);

        String code = ollirTypes.nextTemp() + notOllirType;
        computation.append(code);

        // Assignment Code
        computation.append(SPACE);
        computation.append(ASSIGN).append(notOllirType);
        computation.append(SPACE);

        // Not Code
        computation.append("!.bool ").append(expression.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        StringBuilder computation = new StringBuilder();

        // Create new temp to store the result
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);

        String code;

        // Code to compute the binary expression itself
        if (node.get("op").equals("&&")) {
            // Code to compute left hand side expression
            OllirExprResult lhs = visit(node.getChild(0));
            computation.append(lhs.getComputation());

            // If the operator is && then use short circuit
            int thenLabel = thenLabelCount;
            thenLabelCount += 1;
            int endIfLabel = endIfLabelCount;
            endIfLabelCount += 1;

            code = ollirTypes.nextTemp("andTemp") + resOllirType;

            // Create "If (lhs expression) then continue else skip to end" condition
            computation.append("if (").append(lhs.getCode()).append(')').append(SPACE);
            computation.append("goto").append(SPACE).append("shortCircuitThen").append(thenLabel).append(END_STMT);

            // Code for Else path
            computation.append(code);

            computation.append(SPACE);
            computation.append(ASSIGN).append(".bool");
            computation.append(SPACE);

            computation.append("0.bool").append(END_STMT);

            computation.append("goto").append(SPACE).append("shortCircuitEndIf").append(endIfLabel).append(END_STMT);

            // Code for Then path
            computation.append("shortCircuitThen").append(thenLabel).append(":\n");

            // Compute right hand side expression
            OllirExprResult rhs = visit(node.getChild(1));
            computation.append(rhs.getComputation());

            // Assign result of right hand side expression to result
            computation.append(code);

            computation.append(SPACE);
            computation.append(ASSIGN).append(".bool");
            computation.append(SPACE);

            computation.append(rhs.getCode()).append(END_STMT);

            computation.append("shortCircuitEndIf").append(endIfLabel).append(":\n");
        } else {
            // Code to compute both child expressions
            OllirExprResult lhs = visit(node.getChild(0));
            OllirExprResult rhs = visit(node.getChild(1));

            computation.append(lhs.getComputation());
            computation.append(rhs.getComputation());

            code = ollirTypes.nextTemp() + resOllirType;
            computation.append(code);

            // Assignment Code
            computation.append(SPACE);
            computation.append(ASSIGN).append(resOllirType);
            computation.append(SPACE);

            computation.append(lhs.getCode()).append(SPACE);
            computation.append(node.get("op")).append(resOllirType).append(SPACE);
            computation.append(rhs.getCode()).append(END_STMT);
        }

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitArrayLiteral(JmmNode node, Void unused) {

        StringBuilder computation = new StringBuilder();

        // Create new temp to store the array
        Type arrayType = types.getExprType(node);
        String arrayOllirType = ollirTypes.toOllirType(arrayType);

        String temp = ollirTypes.nextTemp();
        String code = temp + arrayOllirType;
        computation.append(code);

        // Assignment Code
        computation.append(SPACE);
        computation.append(ASSIGN).append(arrayOllirType);
        computation.append(SPACE);

        // Array Creation Code
        computation.append("new(array, ").append(node.getNumChildren()).append(".i32)")
                .append(arrayOllirType).append(END_STMT);

        // Assign each value to the correct array position
        for (int i = 0; i < node.getNumChildren(); i++) {
            // Code to compute expression
            OllirExprResult value = visit(node.getChild(i));
            computation.append(value.getComputation());

            // Array Access Code
            computation.append(temp).append('[').append(i).append(".i32].i32");

            // Assignment Code
            computation.append(SPACE);
            computation.append(ASSIGN).append(".i32");
            computation.append(SPACE);

            // Value Code
            computation.append(value.getCode()).append(END_STMT);
        }

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitInteger(JmmNode node, Void unused) {

        Type intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;

        return new OllirExprResult(code);
    }

    private OllirExprResult visitBoolean(JmmNode node, Void unused) {

        Type boolType = types.getExprType(node);
        String ollirBoolType = ollirTypes.toOllirType(boolType);
        String code = (node.get("value").equals("true") ? "1" : "0") + ollirBoolType;

        return new OllirExprResult(code);
    }

    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        StringBuilder computation = new StringBuilder();

        // Get every field variable
        List<String> field_names = table.getFields().stream()
                .map(Symbol::getName).toList();

        String code;
        String id = node.get("name");
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        // Field variables have different behaviour
        if(field_names.contains(node.get("name"))) {
            code = ollirTypes.nextTemp() + ollirType;

            computation.append(code);

            computation.append(SPACE);
            computation.append(ASSIGN).append(ollirType);
            computation.append(SPACE);

            computation.append(GETFIELD + "(this, ").append(id).append(ollirType).append(")");
            computation.append(ollirType);
            computation.append(END_STMT);
        } else {
            code = id + ollirType;
        }

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitThis(JmmNode node, Void unused) {
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = "this" + ollirType;

        return new OllirExprResult(code);
    }

    /**
     * Default visitor. Visits every child node and return an empty result.
     *
     * @param node
     * @param unused
     * @return
     */
    private OllirExprResult defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return OllirExprResult.EMPTY;
    }
}
