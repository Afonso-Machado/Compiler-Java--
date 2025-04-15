package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.awt.desktop.SystemSleepEvent;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(NEW_CLASS, this::visitNewClass);
        addVisit(NEW_ARRAY, this::visitNewArray);
        addVisit(ARRAY_ACCESS, this::visitArrayAccess);
        addVisit(METHOD_CALL, this::visiMethodCall);
        addVisit(BOOLEAN_LITERAL, this::visitBoolean);
        addVisit(ARRAY_LENGTH, this::visitArrayLength);

//        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitArrayLength(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // code to compute self
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        Type ChildType = types.getExprType(node.getChild(0));
        String ChildOllirType = ollirTypes.toOllirType(ChildType);

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append("arraylength(" + node.getChild(0).get("name")).append(ChildOllirType).append(")").append(resOllirType).append(END_STMT);

        return new OllirExprResult(code, computation);
    }
    private OllirExprResult visitBoolean(JmmNode node, Void unused) {
        Type boolType = types.getExprType(node);
        String ollirBoolType = ollirTypes.toOllirType(boolType);
        String code = (node.get("value").equals("true") ? "1" : "0") + ollirBoolType;
        return new OllirExprResult(code);
    }
    private OllirExprResult visiMethodCall(JmmNode node, Void unused){
            StringBuilder computation = new StringBuilder();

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
            return new OllirExprResult(code, computation);

    }
    private OllirExprResult visitArrayAccess(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();

        // code to compute self
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + ".i32"; //constroi lado esquerdo da computaçao

        var acessExpr = visit(node.getChild(1));

        computation.append(acessExpr.getComputation());
        System.out.println("acessExpr: " + acessExpr.getComputation());
        //computation ->  tmp0.i32 :=.i32 a.array.i32[0.i32].i32;
        //code -> tmp1.C
        computation.append(code).append(SPACE)
                .append(ASSIGN).append(".i32").append(SPACE)
                .append(node.getChild(0).get("name")).append(resOllirType).append("[" + acessExpr.getCode() + ']').append(".i32")
                .append(END_STMT);

        return new OllirExprResult(code, computation);

    }
    private OllirExprResult visitNewArray(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();

        // code to compute self
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType; //constroi lado esquerdo da computaçao



        //computation ->  tmp0.array.i32 :=.array.i32 new(array, 1.i32).array.i32;
        //code -> tmp1.C
        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append("new(").append("array, " + node.getChild(0).get("value") + ".i32").append(")").append(resOllirType)
                .append(END_STMT);

        return new OllirExprResult(code, computation);
    }
    private OllirExprResult visitNewClass(JmmNode node, Void unused){

        StringBuilder computation = new StringBuilder();

        // code to compute self
        Type resType = types.getExprType(node); //C
        String resOllirType = ollirTypes.toOllirType(resType); //C
        String code = ollirTypes.nextTemp() + resOllirType; //constroi lado esquerdo da computaçao

        //computation -> tmp1.C :=.C new(C).C;
        //code -> tmp1.C
        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append("new(").append(node.get("name")).append(")").append(resOllirType)
                .append(END_STMT);


        return new OllirExprResult(code, computation);

    }
    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        // code to compute self
        Type resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        Type type = types.getExprType(node);
        computation.append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        var id = node.get("name");
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = id + ollirType;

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
