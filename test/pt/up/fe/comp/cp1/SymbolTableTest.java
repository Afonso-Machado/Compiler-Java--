package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.specs.util.SpecsIo;

import static org.junit.Assert.*;

/**
 * Test variable lookup.
 */
public class SymbolTableTest {

    static JmmSemanticsResult getSemanticsResult(String filename) {
        return TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/" + filename));
    }

    static JmmSemanticsResult test(String filename, boolean fail) {
        var semantics = getSemanticsResult(filename);
        if (fail) {
            TestUtils.mustFail(semantics.getReports());
        } else {
            TestUtils.noErrors(semantics.getReports());
        }
        return semantics;
    }


    /**
     * Test if fields are not being accessed from static methods.
     */
    @Test
    public void NumImports() {
        var semantics = test("symboltable/Imports.jmm", false);
        assertEquals(2, semantics.getSymbolTable().getImports().size());
    }

    @Test
    public void ClassAndSuper() {
        var semantics = test("symboltable/Super.jmm", false);
        assertEquals("Super", semantics.getSymbolTable().getClassName());
        assertEquals("UltraSuper", semantics.getSymbolTable().getSuper());

    }

    @Test
    public void Fields() {
        var semantics = test("symboltable/MethodsAndFields.jmm", false);
        var fields = semantics.getSymbolTable().getFields();
        assertEquals(3, fields.size());
        var checkInt = 0;
        var checkBool = 0;
        var checkObj = 0;

        for (var f : fields) {
            switch (f.getType().getName()) {
                case "MethodsAndFields":
                    checkObj++;
                    break;
                case "boolean":
                    checkBool++;
                    break;
                case "int":
                    checkInt++;
                    break;
            }
        }
        ;
        assertEquals("Field of type int", 1, checkInt);
        assertEquals("Field of type boolean", 1, checkBool);
        assertEquals("Field of type object", 1, checkObj);

    }

    @Test
    public void Methods() {
        var semantics = test("symboltable/MethodsAndFields.jmm", false);
        var st = semantics.getSymbolTable();
        var methods = st.getMethods();
        assertEquals(5, methods.size());
        var checkInt = 0;
        var checkBool = 0;
        var checkObj = 0;
        var checkAll = 0;

        for (var m : methods) {
            var ret = st.getReturnType(m);
            var numParameters = st.getParameters(m).size();
            System.out.println(numParameters);
            switch (ret.getName()) {
                case "MethodsAndFields":
                    checkObj++;
                    assertEquals("Method " + m + " parameters", 0, numParameters);
                    break;
                case "boolean":
                    checkBool++;
                    assertEquals("Method " + m + " parameters", 0, numParameters);
                    break;
                case "int":
                    if (ret.isArray()) {
                        checkAll++;
                        assertEquals("Method " + m + " parameters", 3, numParameters);
                    } else {
                        checkInt++;
                        assertEquals("Method " + m + " parameters", 0, numParameters);
                    }
                    break;

            }
        }
        ;
        assertEquals("Method with return type int", 1, checkInt);
        assertEquals("Method with return type boolean", 1, checkBool);
        assertEquals("Method with return type object", 1, checkObj);
        assertEquals("Method with three arguments", 1, checkAll);


    }

    @Test
    public void Parameters() {
        var semantics = test("symboltable/Parameters.jmm", false);
        var st = semantics.getSymbolTable();
        var methods = st.getMethods();
        assertEquals(1, methods.size());

        var parameters = st.getParameters(methods.get(0));
        assertEquals(3, parameters.size());
        assertEquals("Parameter 1", "int", parameters.get(0).getType().getName());
        assertEquals("Parameter 2", "boolean", parameters.get(1).getType().getName());
        assertEquals("Parameter 3", "Parameters", parameters.get(2).getType().getName());
    }

    @Test
    public void ArrayAndString() {
        var semantics = test("symboltable/ourtests/ArrayAndString.jmm", false);
        var st = semantics.getSymbolTable();

        // Fields in ArraysAndObjects class
        var fields = st.getFields();
        assertEquals(2, fields.size());
        var checkArr = 0;
        var checkStr = 0;

        for (var f : fields) {
            System.out.println(f.getType());
            switch (f.getType().getName()) {
                case "int":
                    if(f.getType().isArray())
                        checkArr++;
                    break;
                case "String":
                    checkStr++;
                    break;
            }
        }
        assertEquals("Field of type int[]", 1, checkArr);
        assertEquals("Field of type String", 1, checkStr);

        // Method "method"
        var methods = st.getMethods();
        assertEquals(1, methods.size());
        var method = methods.getFirst();
        assertEquals("method", method);
        var returnType = st.getReturnType(method);
        assertEquals("String", returnType.getName());
        assertFalse(returnType.isArray());

        var parameters = st.getParameters(method);
        assertEquals(0, parameters.size());
    }

    @Test
    public void testMethodWithVararg() {
        var semantics = test("symboltable/ourtests/MethodWithVararg.jmm", false);


        var st = semantics.getSymbolTable();
        var methods = st.getMethods();
        assertEquals(2, methods.size()); // sum and main
        assertEquals("sum", methods.getFirst());

        // Validate parameters of the method "sum"
        var params = st.getParameters("sum");
        assertEquals(1, params.size());
        assertEquals("int", params.getFirst().getType().getName());  // Varargs as int type
        assertTrue(params.getFirst().getType().isArray()); // If it is an array
        assertEquals(Boolean.TRUE, params.getFirst().getType().getObject("isVarArg")); // If it is a VarArg
    }
}
