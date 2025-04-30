package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;

import java.util.*;

public class LivenessAnalyzer {

    private final Method method;
    private final Map<Node, Set<String>> defSets;
    private final Map<Node, Set<String>> useSets;
    private final Map<Node, Set<String>> liveInSets;
    private final Map<Node, Set<String>> liveOutSets;

    public LivenessAnalyzer(Method method) {
        this.method = method;
        this.defSets = new HashMap<>();
        this.useSets = new HashMap<>();
        this.liveInSets = new HashMap<>();
        this.liveOutSets = new HashMap<>();

        // initialize def, use, liveIn and liveOut sets for each instruction
        for (Instruction inst : method.getInstructions()) {
            defSets.put(inst, new HashSet<>());
            useSets.put(inst, new HashSet<>());
            liveInSets.put(inst, new HashSet<>());
            liveOutSets.put(inst, new HashSet<>());
        }

        // also for begin node and end node
        defSets.put(method.getBeginNode(), new HashSet<>());
        useSets.put(method.getBeginNode(), new HashSet<>());
        liveInSets.put(method.getBeginNode(), new HashSet<>());
        liveOutSets.put(method.getBeginNode(), new HashSet<>());

        defSets.put(method.getEndNode(), new HashSet<>());
        useSets.put(method.getEndNode(), new HashSet<>());
        liveInSets.put(method.getEndNode(), new HashSet<>());
        liveOutSets.put(method.getEndNode(), new HashSet<>());
    }

    public void analyze() {
        // calculate def and use sets for each instruction
        calculateDefUse();


        // calculate live in and live out sets over all instructions while there are changes to either the live-ins or live-outs sets of any instruction
        boolean changed;
        do {
            changed = false;

            // reverse order for efficiency (not sure about thi)
            for (int i = method.getInstructions().size() - 1; i >= 0; i--) {
                Instruction inst = method.getInstructions().get(i);
                changed |= updateLivenessForInstruction(inst);
            }

            // also for begin and end node
            changed |= updateLivenessForInstruction(method.getBeginNode());
            changed |= updateLivenessForInstruction(method.getEndNode());

        } while (changed);
    }

    private void calculateDefUse() {
        for (Instruction inst : method.getInstructions()) {
            calculateDefUseForInstruction(inst);
        }
    }

    private void calculateDefUseForInstruction(Instruction inst) {
        Set<String> def = defSets.get(inst);
        Set<String> use = useSets.get(inst);


        switch (inst.getInstType()) {
            case ASSIGN:
                AssignInstruction assignInst = (AssignInstruction) inst;

                // add the definition to def set
                if (assignInst.getDest() instanceof Operand dest) {
                    if (!dest.getName().equals("this") && !isParameter(dest.getName())) { //we ignore "this" and params because they are not subject to reallocation
                        def.add(dest.getName());
                    }
                }

                collectUses(assignInst.getRhs(), use); // put uses in use set from rhs of assign
                break;
            /*
            case CALL:
                CallInstruction callInst = (CallInstruction) inst;
                // add the operands
                for (Element elem : callInst.getOperands()) {
                    if (elem instanceof Operand op) {
                        if (!op.getName().equals("this") && !isParameter(op.getName())) {
                            use.add(op.getName());
                        }
                    }
                }
                break;


            case PUTFIELD:
                PutFieldInstruction putFieldInst = (PutFieldInstruction) inst;
                if (putFieldInst.getObject() != null) {
                    use.add(putFieldInst.getObject().getName());
                }
                if (putFieldInst.getValue() instanceof Operand) {
                    use.add(((Operand) putFieldInst.getValue()).getName());
                }
                break;

            case GETFIELD:
                GetFieldInstruction getFieldInst = (GetFieldInstruction) inst;
                if (getFieldInst.getObject() != null) {
                    use.add(getFieldInst.getObject().getName());
                }
                break;

            case BINARYOPER:
                BinaryOpInstruction binaryInst = (BinaryOpInstruction) inst;
                if (binaryInst.getLeftOperand() instanceof Operand) {
                    use.add(((Operand) binaryInst.getLeftOperand()).getName());
                }
                if (binaryInst.getRightOperand() instanceof Operand) {
                    use.add(((Operand) binaryInst.getRightOperand()).getName());
                }
                break;

            case UNARYOPER:
                UnaryOpInstruction unaryInst = (UnaryOpInstruction) inst;
                if (unaryInst.getOperand() instanceof Operand) {
                    use.add(((Operand) unaryInst.getOperand()).getName());
                }
                break;

            case BRANCH:
                CondBranchInstruction branchInst = (CondBranchInstruction) inst;
                for (Element elem : branchInst.getOperands()) {
                    if (elem instanceof Operand) {
                        use.add(((Operand) elem).getName());
                    }
                }
                break;
                */
        }
        System.out.println("Def: " + def);
        System.out.println("Use: " + use);
    }

    private void collectUses(Instruction inst, Set<String> use) {
        /*
        if (inst instanceof BinaryOpInstruction binaryInst) {
            if (binaryInst.getLeftOperand() instanceof Operand op) {
                if (!op.getName().equals("this") && !isParameter(op.getName())) {
                    use.add(op.getName());
                }
            }
            if (binaryInst.getRightOperand() instanceof Operand op) {
                if (!op.getName().equals("this")&& !isParameter(op.getName())) {
                    use.add(op.getName());
                }
            }
        } else if (inst instanceof UnaryOpInstruction unaryInst) {
            if (unaryInst.getOperand() instanceof Operand op) {
                if (!op.getName().equals("this") && !isParameter(op.getName())) {
                    use.add(op.getName());
                }
            }
        } else if (inst instanceof SingleOpInstruction singleInst) {
            if (singleInst.getSingleOperand() instanceof Operand op) {
                if (!op.getName().equals("this") && !isParameter(op.getName())) {
                    use.add(op.getName());
                }
            }
        }

         */
        System.out.println("collectUses: " + inst);
        switch (inst.getInstType()) {


            case BINARYOPER:
                BinaryOpInstruction binaryInst = (BinaryOpInstruction) inst;
                if (binaryInst.getLeftOperand() instanceof Operand op) {
                    if (!op.getName().equals("this") && !isParameter(op.getName())) {
                        use.add(op.getName());
                    }
                }
                if (binaryInst.getRightOperand() instanceof Operand op) {
                    if (!op.getName().equals("this")&& !isParameter(op.getName())) {
                        use.add(op.getName());
                    }
                }
                break;

            case UNARYOPER:
                UnaryOpInstruction unaryInst = (UnaryOpInstruction) inst;
                if (unaryInst.getOperand() instanceof Operand op) {
                    if (!op.getName().equals("this") && !isParameter(op.getName())) {
                        use.add(op.getName());
                    }
                }
                break;

            case NOPER:
                SingleOpInstruction singleInst = (SingleOpInstruction) inst;
                if (singleInst.getSingleOperand() instanceof Operand op) {
                    if (!op.getName().equals("this") && !isParameter(op.getName())) {
                        use.add(op.getName());
                    }
                }
                break;

            case CALL:
                CallInstruction callInst = (CallInstruction) inst;
                for (Element elem : callInst.getOperands()) {
                    if (elem instanceof Operand op && method.getVarTable().containsKey(op.getName())) {
                        if (!op.getName().equals("this") && !isParameter(op.getName())) {
                            use.add(op.getName());
                        }
                    }
                }
                break;

            default:
                // if GETFIELD GOES HERE NOTHING TO DO
                break;

        }

    }

    private boolean updateLivenessForInstruction(Node node) {
        boolean changed = false;

        // calculate set of live-outs (union of live ins of sucessors)
        Set<String> newLiveOut = new HashSet<>();
        for (Node succ : node.getSuccessors()) {
            newLiveOut.addAll(liveInSets.get(succ));
        }

        // see if there was a change in the live out set
        if (!liveOutSets.get(node).equals(newLiveOut)) {
            liveOutSets.get(node).clear();
            liveOutSets.get(node).addAll(newLiveOut);
            changed = true;
        }

        // calculate new live in set (uses of instruction plus the live-outs of that instruction minus the definitions)
        Set<String> newLiveIn = new HashSet<>(useSets.get(node));
        Set<String> outMinusDef = new HashSet<>(liveOutSets.get(node));
        outMinusDef.removeAll(defSets.get(node));
        newLiveIn.addAll(outMinusDef);

        // see if there was a change in live in set
        if (!liveInSets.get(node).equals(newLiveIn)) {
            liveInSets.get(node).clear();
            liveInSets.get(node).addAll(newLiveIn);
            changed = true;
        }

        return changed;
    }



    private boolean isParameter(String varName) {
        for (Element param : method.getParams()) {
            if (param instanceof Operand && ((Operand) param).getName().equals(varName)) {
                return true;
            }
        }
        return false;
    }

    // getters for sets
    public Map<Node, Set<String>> getDefSets() {
        return defSets;
    }

    public Map<Node, Set<String>> getLiveOutSets() {
        return liveOutSets;
    }
}