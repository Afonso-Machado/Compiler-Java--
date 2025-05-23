package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ClassKind;
import org.specs.comp.ollir.type.ClassType;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private static final String FIELD = ".field ";

    private final OllirResult ollirResult;

    private int labelCounter = 0;

    private int limit_locals;
    private int limit_stack;
    private int stack_size;

    private Set<String> initializedArrays;
    private Set<String> variables_of_rhs_of_add;



    List<Report> reports;

    String code;

    Method currentMethod;

    private final JasminUtils types;

    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;

        types = new JasminUtils(ollirResult);

        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(CallInstruction.class, this::generateCall);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(NewInstruction.class, this::generateNew);
        generators.put(CondBranchInstruction.class, this::generateCondBranch);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOp);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLength);
        generators.put(ArrayOperand.class, this::generateArrayOperand);



    }

    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        code.append("; ").append(node.getClass().getName()).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String build() {
        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        var fullSuperClass = classUnit.getSuperClass() != null ? classUnit.getSuperClass() : "java/lang/Object";

        code.append(".super ").append(fullSuperClass).append(NL);

        // generate class fields
        for (var field : classUnit.getFields()) {
            code.append(FIELD).append(types.getModifier(field.getFieldAccessModifier()))
                    .append("'" +  field.getFieldName() + "' ")
                    .append(types.toJasminType(field.getFieldType()))
                    .append(NL);

        }
        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {

            // Ignore constructor, since there is always one constructor
            // that receives no arguments, and has been already added
            // previously
            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putField) {
        var code = new StringBuilder();
        var fieldname = putField.getField().getName();
        // load object reference
        code.append("aload_0").append(NL);
        stack_size++;
        // load value to store
        code.append(apply(putField.getValue()));
        code.append("putfield ")
                .append(ollirResult.getOllirClass().getClassName())
                .append("/")
                .append(fieldname)
                .append(" ")
                .append(types.toJasminType(putField.getField().getType()));
        code.append(NL);
        if(stack_size > limit_stack) {
            limit_stack = stack_size;

        }
        stack_size = 0;
        return code.toString();
    }

    private String generateGetField(GetFieldInstruction getField) {
        var code = new StringBuilder();
        var fieldname = getField.getField().getName();
        // load object reference
        code.append("aload_0").append(NL);
        stack_size++;
        // load value to store
        code.append("getfield ")
                .append(ollirResult.getOllirClass().getClassName())
                .append("/")
                .append(fieldname)
                .append(" ")
                .append(types.toJasminType(getField.getField().getType()));
        code.append(NL);

        return code.toString();
    }

    private String generateMethod(Method method) {
        // set method
        currentMethod = method;
        labelCounter = 0;
        initializedArrays = new HashSet<>();
        limit_locals = 0;
        System.out.println("Generating method " + method.getVarTable());
        method.getVarTable().values().forEach(
                var -> {
                    if (var.getVirtualReg() + 1 > limit_locals) {
                        limit_locals = var.getVirtualReg() + 1;
                    }
                }
        );
        limit_stack = 0;
        stack_size = 0;

        System.out.println(method.getVarTable());
        var code = new StringBuilder();

        // calculate modifier
        var modifier = types.getModifier(method.getMethodAccessModifier());

        var methodName = method.getMethodName();
        StringBuilder params = new StringBuilder();

        for(var param : method.getParams()) {
            params.append(types.toJasminType(param.getType()));
        }

        var returnType = types.toJasminType(method.getReturnType());



        code.append("\n.method ").append(modifier);

        if(method.isStaticMethod()) code.append("static ");

        code.append(methodName).append("(").append(params).append(")").append(returnType).append(NL);


        var instructionCode = new StringBuilder();
        for (var inst : method.getInstructions()) {

            if(method.getLabels(inst).size() > 0)instructionCode.append(method.getLabels(inst).get(0) + ":").append(NL);
            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));

            instructionCode.append(instCode);
            if(inst instanceof CallInstruction callInstruction){
                String classType;
                if(ClassType.is(callInstruction.getCaller().getType(), ClassKind.CLASS)){ //if it is a class calling directly
                    classType = ((Operand) callInstruction.getCaller()).getName();
                }
                else{ //if it is an object
                    classType = ((ClassType) callInstruction.getCaller().getType()).getName();
                }

                if(classType.equals(ollirResult.getOllirClass().getClassName()) && !callInstruction.getInvocationKind().toLowerCase().equals("invokespecial")) instructionCode.append("pop").append(NL);
            }
        }
        // Add limits
        code.append(TAB).append(".limit stack " + limit_stack).append(NL);
        code.append(TAB).append(".limit locals " + limit_locals).append(NL);
        code.append(instructionCode);
        code.append(".end method\n");

        // unset method
        currentMethod = null;
        //System.out.println("ENDING METHOD " + method.getMethodName());
        return code.toString();
    }
    private String generateArrayLength(ArrayLengthInstruction arrayLength) {
        var code = new StringBuilder();
        System.out.println("Generating array length " + arrayLength.getCaller());
        code.append(apply(arrayLength.getCaller()));
        code.append("arraylength").append(NL);

        return code.toString();
    }
    private String generateNew(NewInstruction newInst) {
        var code = new StringBuilder();
        System.out.println("Generating new " + newInst);
        if(newInst.getOperands().size() > 1) {
            code.append(apply(newInst.getOperands().get(1)));
            code.append("newarray int").append(NL);
        }
        else {
            code.append("new ").append(((Operand) newInst.getOperands().get(0)).getName()).append(NL);

        }

        return code.toString();
    }
    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();
        // generate code for loading what's on the right
        // store value in the stack in destination
        var lhs = assign.getDest();

        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }

        var operand = (Operand) lhs;



        //check is if it is an increment

        if(assign.getRhs() instanceof BinaryOpInstruction binaryOpInstruction && binaryOpInstruction.getOperation().getOpType().equals(OperationType.ADD)) {
            if(binaryOpInstruction.getLeftOperand() instanceof Operand leftOperand && binaryOpInstruction.getRightOperand() instanceof LiteralElement rightLiteral) {
                if(leftOperand.getName().equals(((Operand) lhs).getName())) {


                int regNumber = currentMethod.getVarTable().get(leftOperand.getName()).getVirtualReg();
                code.append("iinc " + regNumber + " " + rightLiteral.getLiteral());


                }

            }
            else if(binaryOpInstruction.getLeftOperand() instanceof LiteralElement leftLiteral && binaryOpInstruction.getRightOperand() instanceof Operand rightOperand) {
                if(rightOperand.getName().equals(((Operand) lhs).getName())) {

                    //check is the left operand is the same as the lhs

                    int regNumber = currentMethod.getVarTable().get(rightOperand.getName()).getVirtualReg();
                    code.append("iinc " + regNumber + " " + leftLiteral.getLiteral());


                }

            }
            code.append(NL);
            return code.toString();
        }


        if(types.toJasminType(lhs.getType()).equals("[I") && assign.getRhs() instanceof NewInstruction) {
            initializedArrays.add(((Operand) lhs).getName());
        }
        if(types.toJasminType(lhs.getType()).equals("[I") && assign.getRhs() instanceof SingleOpInstruction) {
            initializedArrays.add(((Operand) lhs).getName());
        }

        if(lhs instanceof ArrayOperand arrayOperand) {
            if(initializedArrays.contains(arrayOperand.getName())){
                code.append("aload");
            }
            else {
                code.append("iload");
            }
            int regNumber = currentMethod.getVarTable().get(arrayOperand.getName()).getVirtualReg();
            if(regNumber < 4){
                code.append( "_" + regNumber);
            }
            else {
                code.append(" " + regNumber);
            }
            stack_size++;
            code.append(NL).append(apply(arrayOperand.getIndexOperands().get(0)));
            code.append(apply(assign.getRhs()));
            code.append("iastore").append(NL);
        }
        else {
            code.append(apply(assign.getRhs()));
            // get register
            var reg = currentMethod.getVarTable().get(operand.getName());
            if (types.toJasminType(assign.getTypeOfAssign()).equals("I") || types.toJasminType(assign.getDest().getType()).equals("Z")) {
                code.append("istore");
            } else {
                code.append("astore");
            }


            if (reg.getVirtualReg() < 4) {
                code.append("_" + reg.getVirtualReg());
            } else {
                code.append(" " + reg.getVirtualReg());
            }
        }
        if(stack_size > limit_stack) {
            limit_stack = stack_size;

        }
        stack_size = 0;
        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }
    private String generateUnaryOp(UnaryOpInstruction unaryOp) {
        var code = new StringBuilder();
        System.out.println("Generating unary op " + unaryOp);
        code.append(apply(unaryOp.getOperand()));
        code.append("iconst_1").append(NL);
        code.append("ixor").append(NL);

        return code.toString();
    }
    private String generateCall(CallInstruction callInstruction) {
        var code = new StringBuilder();

        //if it is a virtual call i have to load the object reference
        if(!callInstruction.getInvocationKind().toLowerCase().equals("invokestatic")){
            code.append(apply(callInstruction.getCaller()));
        }

        //Deal with params
        String params = "";
        for(var param : callInstruction.getArguments()) {
            code.append(apply(param));
            params += types.toJasminType(param.getType());
        }
        //

        String classType;
        if(ClassType.is(callInstruction.getCaller().getType(), ClassKind.CLASS)){ //if it is a class calling directly
             classType = ((Operand) callInstruction.getCaller()).getName();
        }
        else{ //if it is an object
            classType = ((ClassType) callInstruction.getCaller().getType()).getName();
        }
        var InvocationKind = callInstruction.getInvocationKind().toLowerCase().equals("invokespecial") ? "invokenonvirtual" : callInstruction.getInvocationKind().toLowerCase();
        code.append(InvocationKind)
                .append(' ')
                .append(classType)
                .append('/')
                .append(((LiteralElement) callInstruction.getMethodName()).getLiteral() + "(" + params +")")
                .append(types.toJasminType(callInstruction.getReturnType())).append(NL);

        if(stack_size > limit_stack) {
            limit_stack = stack_size;

        }
        stack_size = 0;
        return code.toString();
    }

    private String generateLiteral(LiteralElement literal) {

        StringBuilder code = new StringBuilder();
        int intValue = Integer.parseInt(literal.getLiteral());

        if (intValue >= -1 && intValue <= 5) {
            code.append( "iconst_" + (intValue == -1 ? "m1" : intValue));
        } else if (intValue >= -128 && intValue <= 127) {
            code.append("bipush " + intValue);
        } else if (intValue >= -32768 && intValue <= 32767) {
            code.append( "sipush " + intValue);
        } else {
            code.append("ldc " + intValue);
        }

        code.append(NL);
        stack_size++;
        return code.toString();

    }

    private String generateOperand(Operand operand) {
        // get register

        StringBuilder code = new StringBuilder();
        String varName = operand.getName();
        String varType = types.toJasminType(operand.getType());

        if(varType.equals("I") || varType.equals("Z")) code.append( "i");
        else code.append("a");

        int regNumber = currentMethod.getVarTable().get(varName).getVirtualReg();
        if(regNumber < 4){
            code.append( "load_" + regNumber);
        }
        else {
            code.append("load " + regNumber);
        }

        code.append(NL);
        stack_size++;
        return code.toString();
    }
    private String generateArrayOperand(ArrayOperand arrayOperand) {
        System.out.println("Generating array operand " + arrayOperand);
        StringBuilder code = new StringBuilder();
        String varName = arrayOperand.getName();
        System.out.println("Type:" + arrayOperand.getType());
        if(initializedArrays.contains(varName) || arrayOperand.getType().toString().equals("STRING")){
            code.append("aload");
        }
        else {
            code.append("iload");
        }
        stack_size++;
        int regNumber = currentMethod.getVarTable().get(varName).getVirtualReg();
        if(regNumber < 4){
            code.append( "_" + regNumber);
        }
        else {
            code.append(" " + regNumber);
        }
        code.append(NL);
        code.append(apply(arrayOperand.getIndexOperands().get(0)));
        if(arrayOperand.getType().toString().equals("STRING")){
            code.append("aaload");
        }
        else {
            code.append("iaload");
        }

        code.append(NL);

        return code.toString();
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();
        variables_of_rhs_of_add = new HashSet<>();


        // load values on the left and on the right
        code.append(apply(binaryOp.getLeftOperand()));
        if(!(binaryOp.getOperation().getOpType().equals(OperationType.LTH) && binaryOp.getRightOperand() instanceof LiteralElement  literalElement && literalElement.getLiteral().equals("0")))
            code.append(apply(binaryOp.getRightOperand()));

        // apply operation
        var op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "iadd";
            case MUL -> "imul";
            case SUB -> "isub";
            case DIV -> "idiv";
            case LTH -> {
                if(binaryOp.getRightOperand() instanceof LiteralElement  literalElement && literalElement.getLiteral().equals("0"))
                    yield "iflt";

                else yield "if_icmplt";
            }
            case GTE -> "if_icmpge";
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };


        //case of LTH
        if (binaryOp.getOperation().getOpType().equals(OperationType.LTH) ||
                binaryOp.getOperation().getOpType().equals(OperationType.GTE)) {
            if(stack_size > limit_stack) {
                limit_stack = stack_size;
            }
            stack_size = 0;
            code.append(op);
            code.append(" j_true_").append(labelCounter).append(NL);
            code.append("iconst_0").append(NL);
            stack_size++;
            if(stack_size > limit_stack) {
                limit_stack = stack_size;
            }
            stack_size = 0;
            code.append("goto j_end").append(labelCounter).append(NL);
            code.append("j_true_").append(labelCounter + ":").append(NL);
            code.append("iconst_1").append(NL);
            stack_size++;
            if(stack_size > limit_stack) {
                limit_stack = stack_size;
            }
            stack_size = 0;
            code.append("j_end").append(labelCounter).append(":").append(NL);
            labelCounter++;
        }
        else {
            code.append(op).append(NL);
        }

        return code.toString();
    }
    private String generateGoto(GotoInstruction gotoInst) {
        var code = new StringBuilder();
        code.append("goto ");
        code.append(gotoInst.getLabel());
        code.append(NL);
        if(stack_size > limit_stack) {
            limit_stack = stack_size;
        }
        stack_size = 0;
        return code.toString();
    }
    private String generateCondBranch(CondBranchInstruction condBranch) {
        var code = new StringBuilder();
        System.out.println("Generating cond branch " + apply(condBranch.getCondition()));
        // load value to compare
        code.append(apply(condBranch.getCondition()));
        if(stack_size > limit_stack) {
            limit_stack = stack_size;
        }
        stack_size = 0;
        code.append("ifne ");
        code.append(condBranch.getLabel());
        code.append(NL);



        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {

        var code = new StringBuilder();
        var returnType = types.toJasminType(currentMethod.getReturnType());
        if(returnType.equals("V")) {
            code.append("return").append(NL);
            return code.toString();
        }
        code.append(apply(returnInst.getOperand().get()));


        // load value to return
        if(returnType.equals("I")) {
            code.append("ireturn").append(NL);
        } else {
            code.append("areturn").append(NL);
        }
        if(stack_size > limit_stack) {
            limit_stack = stack_size;

        }
        stack_size = 0;
        return code.toString();
    }
}