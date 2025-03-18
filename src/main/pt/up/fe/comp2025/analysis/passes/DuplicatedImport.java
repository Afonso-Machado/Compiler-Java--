package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.*;

/**
 * Checks for semantic correctness of array access, assignment, and initialization.
 *
 * Ensures:
 * - Array access is done on valid arrays with integer indices.
 * - Array assignments assign values of the correct type.
 * - Array literals contain only elements of the expected type.
 */
public class DuplicatedImport extends AnalysisVisitor {


    @Override
    public void buildVisitor() {
        addVisit(Kind.CLASS_DECL, this::visitClassStmt);
        addVisit(Kind.PROGRAM, this::visitImportStmt);
    }

    /**
     * Checks that array access is done on a valid array and uses an integer index.
     */

    private Void visitClassStmt(JmmNode node,SymbolTable table){
        if(table.getImports().contains(node.get("name"))){
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    Integer.parseInt(node.get("lineStart")),
                    Integer.parseInt(node.get("colStart")),
                    String.format("Declared class %s that is already imported!",node.get("name")),
                    null
            ));
        }
        return null;
    }

    private Void visitImportStmt(JmmNode node,SymbolTable table){
        Map<String, Set<String>> importsMap = new HashMap<>();
        for (JmmNode child : node.getChildren(Kind.IMPORT_DECL)){
            importsMap.computeIfAbsent(child.get("ID"), k -> new HashSet<>()).add(child.get("packageName"));

        }
        System.out.println(importsMap);
        for (Map.Entry<String, Set<String>> entry : importsMap.entrySet()) {
            if(entry.getValue().size() > 1){
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        Integer.parseInt(node.get("lineStart")),
                        Integer.parseInt(node.get("colStart")),
                        String.format("The class %s is being imported from two different paths!",entry.getKey()),
                        null
                ));
                return null;
            }
        }

        return null;
    }



}
