package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.HashMap;
import java.util.Map;

public class JasminUtils {

    private final OllirResult ollirResult;

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
    }


    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public String toJasminType(Type type) {
        String typeName = type.toString();

        switch (typeName) {
            case "INT32" -> typeName = "I";
            case "BOOLEAN" -> typeName = "Z";
            case "VOID" -> typeName = "V";
            case "STRING" -> typeName = "Ljava/lang/String;";
            case "STRING[]" -> typeName = "[Ljava/lang/String;";
            case "INT32[]" -> typeName = "[I";
            default -> typeName = "L" + ((ClassType) type).getName() + ";"; //default OBJECTREF type
        }

        return typeName;

    }

}
