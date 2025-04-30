/**
 * Copyright 2022 SPeCS.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License. under the License.
 */

package pt.up.fe.comp.cp2;

import org.junit.Test;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ConfigOptions;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class OptimizationsTest {
    private static final String BASE_PATH = "pt/up/fe/comp/cp2/optimizations/";

    static OllirResult getOllirResult(String filename) {
        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), Collections.emptyMap(), false);
    }

    static OllirResult getOllirResultOpt(String filename) {
        Map<String, String> config = new HashMap<>();
        config.put(ConfigOptions.getOptimize(), "true");

        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    static OllirResult getOllirResultRegalloc(String filename, int maxRegs) {
        Map<String, String> config = new HashMap<>();
        config.put(ConfigOptions.getRegister(), Integer.toString(maxRegs));


        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    @Test
    public void regAllocSimple() {

        String filename = "reg_alloc/regalloc_no_change.jmm";
        int expectedTotalReg = 4;
        int configMaxRegs = 2;

        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        // Number of registers might change depending on what temporaries are generated, no use comparing with original

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedTotalReg + ", is " + actualNumReg,
                actualNumReg == expectedTotalReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();
        var aReg = varTable.get("a").getVirtualReg();
        CpUtils.assertNotEquals("Expected registers of variables 'a' and 'b' to be different", aReg, varTable.get("b").getVirtualReg(), optimized);
    }


    @Test
    public void regAllocSequence() {

        String filename = "reg_alloc/regalloc.jmm";
        int expectedTotalReg = 3;
        int configMaxRegs = 1;

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int originalNumReg = CpUtils.countRegisters(CpUtils.getMethod(original, "soManyRegisters"));
        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        CpUtils.assertNotEquals("Expected number of registers to change with -r flag\n\nOriginal regs:" + originalNumReg + "\nNew regs: " + actualNumReg,
                originalNumReg, actualNumReg,
                optimized);

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedTotalReg + ", is " + actualNumReg,
                actualNumReg == expectedTotalReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();
        var aReg = varTable.get("a").getVirtualReg();
        CpUtils.assertEquals("Expected registers of variables 'a' and 'b' to be the same", aReg, varTable.get("b").getVirtualReg(), optimized);
        CpUtils.assertEquals("Expected registers of variables 'a' and 'c' to be the same", aReg, varTable.get("c").getVirtualReg(), optimized);
        CpUtils.assertEquals("Expected registers of variables 'a' and 'd' to be the same", aReg, varTable.get("d").getVirtualReg(), optimized);

    }
    @Test
    public void regAllocWithFields() {

        String filename = "reg_alloc/ourtests/regallocWithFields.jmm";
        int expectedTotalReg = 4;
        int configMaxRegs = 2;

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int originalNumReg = CpUtils.countRegisters(CpUtils.getMethod(original, "soManyRegisters"));
        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        CpUtils.assertNotEquals("Expected number of registers to change with -r flag\n\nOriginal regs:" + originalNumReg + "\nNew regs: " + actualNumReg,
                originalNumReg, actualNumReg,
                optimized);

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedTotalReg + ", is " + actualNumReg,
                actualNumReg == expectedTotalReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();

        CpUtils.assertNotEquals("Expected registers of variables 'b' and 'temp0' to not be the same", varTable.get("b").getVirtualReg(), varTable.get("temp0").getVirtualReg(), optimized);


    }
    @Test
    public void complexInterference() {

        String filename = "reg_alloc/ourtests/ComplexInterference.jmm";
        int expectedTotalReg = 5;
        int configMaxRegs = 5;

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultRegalloc(filename, configMaxRegs);

        int originalNumReg = CpUtils.countRegisters(CpUtils.getMethod(original, "soManyRegisters"));
        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "soManyRegisters"));

        CpUtils.assertNotEquals("Expected number of registers to change with -r flag\n\nOriginal regs:" + originalNumReg + "\nNew regs: " + actualNumReg,
                originalNumReg, actualNumReg,
                optimized);

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedTotalReg + ", is " + actualNumReg,
                actualNumReg == expectedTotalReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "soManyRegisters").getVarTable();

        CpUtils.assertNotEquals("Expected registers of variables 'c' and 'e' to not be the same", varTable.get("c").getVirtualReg(), varTable.get("e").getVirtualReg(), optimized);


    }


    @Test
    public void constPropSimple() {

        String filename = "const_prop_fold/PropSimple.jmm";

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(),
                optimized);

        var method = CpUtils.getMethod(optimized, "foo");
        CpUtils.assertLiteralReturn("1", method, optimized);
    }

    @Test
    public void constPropWithLoop() {

        String filename = "const_prop_fold/PropWithLoop.jmm";

        OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultOpt(filename);

        CpUtils.assertNotEquals("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                original.getOllirCode(), optimized.getOllirCode(),
                optimized);

        var method = CpUtils.getMethod(optimized, "foo");
        CpUtils.assertLiteralCount("3", method, optimized, 3);
    }

    @Test
    public void constFoldSimple() {

        String filename = "const_prop_fold/FoldSimple.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);


        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "main");
        CpUtils.assertFindLiteral("30", method, optimized);
    }

    @Test
    public void constFoldSequence() {

        String filename = "const_prop_fold/FoldSequence.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);


        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "main");
        CpUtils.assertFindLiteral("14", method, optimized);
    }

    @Test
    public void constPropAnFoldSimple() {

        String filename = "const_prop_fold/PropAndFoldingSimple.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);


        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "main");
        CpUtils.assertFindLiteral("15", method, optimized);
    }

    @Test
    public void constPropIfCondition() {

        String originalFile = "const_prop_fold/ourtests/PropIfCondition.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropIfConditionResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void noConstPropAfterIf() {

        String originalFile = "const_prop_fold/ourtests/noConstPropAfterIf.jmm";
        String expectedFile = "const_prop_fold/ourtests/noConstPropAfterIfResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropAfterIf() {

        String originalFile = "const_prop_fold/ourtests/PropAfterIf.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropAfterIfResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropInsideIf() {

        String originalFile = "const_prop_fold/ourtests/PropInsideIf.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropInsideIfResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropInsideIf2() {

        String originalFile = "const_prop_fold/ourtests/PropInsideIf2.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropInsideIf2Result.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropWhile() {

        String originalFile = "const_prop_fold/ourtests/PropWhile.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropWhileResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constNoPropWhile() {

        String originalFile = "const_prop_fold/ourtests/NoPropWhile.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                original.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropAfterIf2() {

        String originalFile = "const_prop_fold/ourtests/PropAfterIf2.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropAfterIf2Result.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropWhileInsideIf() {

        String originalFile = "const_prop_fold/ourtests/PropWhileInsideIf.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropWhileInsideIfResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropAfterWhile() {

        String originalFile = "const_prop_fold/ourtests/PropAfterWhile.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropAfterWhileResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropArrayAssignment() {

        String originalFile = "const_prop_fold/ourtests/PropArrayAssignment.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropArrayAssignmentResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constPropBoolean() {

        String originalFile = "const_prop_fold/ourtests/PropBoolean.jmm";
        String expectedFile = "const_prop_fold/ourtests/PropBooleanResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constFoldBoolean() {

        String originalFile = "const_prop_fold/ourtests/FoldBoolean.jmm";
        String expectedFile = "const_prop_fold/ourtests/FoldBooleanResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

    @Test
    public void constFoldNegation() {

        String originalFile = "const_prop_fold/ourtests/FoldNegation.jmm";
        String expectedFile = "const_prop_fold/ourtests/FoldNegationResult.jmm";

        var original = getOllirResult(originalFile);
        var optimized = getOllirResultOpt(originalFile);
        var expected = getOllirResult(expectedFile);

        CpUtils.assertEquals("Optimization did not result in expected behaviour",
                expected.getOllirCode(), optimized.getOllirCode(), optimized);
    }

}
