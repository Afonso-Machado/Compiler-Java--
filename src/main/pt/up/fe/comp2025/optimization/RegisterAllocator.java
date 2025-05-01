package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;

import java.util.*;

public class RegisterAllocator {

    private final Method method;
    private final Map<String, Set<String>> interferenceGraph;
    private final Map<String, Integer> colorAssignment;
    private final int numRegisters;
    private final LivenessAnalyzer livenessAnalyzer;

    public RegisterAllocator(Method method, int numRegisters) {
        this.method = method;
        this.numRegisters = numRegisters;
        this.interferenceGraph = new HashMap<>();
        this.colorAssignment = new HashMap<>();
        this.livenessAnalyzer = new LivenessAnalyzer(method);

        // initialize interference graph
        for (String var : getVariables()) {
            if(method.getVarTable().get(var).getScope() != VarScope.FIELD)
            interferenceGraph.put(var, new HashSet<>());
        }
    }

    public void allocate() {
        livenessAnalyzer.analyze();


        buildInterferenceGraph();

        colorGraph();

        updateRegisters();
    }

    private void buildInterferenceGraph() {
        Map<Node, Set<String>> liveOutSets = livenessAnalyzer.getLiveOutSets();
        Map<Node, Set<String>> defSets = livenessAnalyzer.getDefSets();

        // for each instruciton
        for (Instruction inst : method.getInstructions()) {
            System.out.println("Instruction: " + inst);
            // for each variable written in a instruction (acho que é so uma no maximo mas nao tenho certeza)
            Set<String> defs = defSets.get(inst);

            // for each variable on live out set of an instruction
            Set<String> liveOut = liveOutSets.get(inst);

            Set<String> liveIN = livenessAnalyzer.getLiveInSets().get(inst);

            System.out.println("Live in: " + liveIN);
            System.out.println("Def: " + defs);
            System.out.println("Live out: " + liveOut);

            Set<String> Union = new HashSet<>(defs);

            Union.addAll(liveOut);

            //two variables interfere if they both appear in the union of the def and live-outs of an instruction

            for (String var1 : Union) {
                for (String var2 : Union) {
                    if (!var1.equals(var2)) {
                        interferenceGraph.get(var1).add(var2);
                    }
                }
            }
            //two variables also interfere if they both appear in the live-ins of an instruction
            for (String var1 : liveIN) {
                for (String var2 : liveIN) {
                    if (!var1.equals(var2)) {
                        interferenceGraph.get(var1).add(var2);
                    }
                }
            }

        }
    }

    private void colorGraph() {

        // allocate register for "this"
        int nextRegister = 0;
        colorAssignment.put("this", nextRegister++);

        //allocate registers for all params
        for (Element param : method.getParams()) {
            if (param instanceof Operand) {
                String paramName = ((Operand) param).getName();
                colorAssignment.put(paramName, nextRegister++);
            }
        }


        // stack of nodes to be removed
        Stack<String> stack = new Stack<>();

        // graph copy
        Map<String, Set<String>> workingGraph = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : interferenceGraph.entrySet()) {
            workingGraph.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        // remove colored nodes (this and params)
        for (String coloredVar : colorAssignment.keySet()) {
            workingGraph.remove(coloredVar);
            for (Set<String> neighbors : workingGraph.values()) {
                neighbors.remove(coloredVar);
            }
        }

        // graph coloring algorithm
        boolean change;
        do {
            change = false;

            // find node with less than K edges
            String nodeToRemove = null;
            for (Map.Entry<String, Set<String>> entry : workingGraph.entrySet()) {
                if (entry.getValue().size() < numRegisters) {
                    nodeToRemove = entry.getKey();
                    break;
                }
            }

            if (nodeToRemove != null) {
                // remove node and put in on the stack
                stack.push(nodeToRemove);
                workingGraph.remove(nodeToRemove);

                // remove node from neighbors
                for (Set<String> adjList : workingGraph.values()) {
                    adjList.remove(nodeToRemove);
                }

                change = true;
            }
        } while (change && !workingGraph.isEmpty());

        // if there are still nodes on the graph, its impossible to color with only numRegisters
        if (!workingGraph.isEmpty()) {
            System.out.println("Not possible to allocate registers with " + numRegisters + " registers");
            return;
        }

        // Color nodes in reverse order
        while (!stack.isEmpty()) {
            String node = stack.pop();
            Set<Integer> usedColors = new HashSet<>();

            // get all colors used by neighbors
            for (String neighbor : interferenceGraph.get(node)) {
                if (colorAssignment.containsKey(neighbor)) {
                    usedColors.add(colorAssignment.get(neighbor));
                }
            }

            // choose the smallest color possible to color the node (one that is not used by neighbors)
            //TODO::Logica pode ser melhorada
            int color = nextRegister;
            while (usedColors.contains(color)) {
                color++;
            }

            // give color to node
            colorAssignment.put(node, color);
        }
    }

    private void updateRegisters() {
        // update registers on varTable of the method
        System.out.println("Color assignment: " + colorAssignment);
        for (Map.Entry<String, Integer> entry : colorAssignment.entrySet()) {
            String varName = entry.getKey();
            int regNum = entry.getValue();
            Descriptor descriptor = method.getVarTable().get(varName);
            if (descriptor != null && descriptor.getScope() == VarScope.LOCAL) { // only for local variables
                descriptor.setVirtualReg(regNum);
            }
        }
    }

    private Set<String> getVariables() {

        // add all varibales from VarTable
        return new HashSet<>(method.getVarTable().keySet());
    }

    public Map<String, Set<String>> getInterferenceGraph() {
        return interferenceGraph;
    }

    public Map<String, Integer> getColorAssignment() {
        return colorAssignment;
    }
}
