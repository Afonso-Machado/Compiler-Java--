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

package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;

public class GrammarTest {


    private static final String IMPORT = "importDecl";
    private static final String MAIN_METHOD = "methodDecl";
    private static final String INSTANCE_METHOD = "methodDecl";
    private static final String STATEMENT = "stmt";
    private static final String EXPRESSION = "expr";

    @Test
    public void testImportSingle() {
        TestUtils.parseVerbose("import bar;", IMPORT);
    }

    @Test
    public void testImportMulti() {
        TestUtils.parseVerbose("import bar.foo.a;", IMPORT);
    }

    @Test
    public void testClass() {
        TestUtils.parseVerbose("class Foo extends Bar {}");
    }

    @Test
    public void testVarDecls() {
        TestUtils.parseVerbose("class Foo {int a; int[] b; int c; boolean d; Bar e;}");
    }

   /*@Test
    public void testVarDeclString() {
        TestUtils.parseVerbose("String aString;", "VarDecl");
    }*/

    @Test
    public void testMainMethodEmpty() {
        TestUtils.parseVerbose("static void main(String[] args) {}", MAIN_METHOD);
    }

    @Test
    public void testInstanceMethodEmpty() {
        TestUtils.parseVerbose("int foo(int anInt, int[] anArray, boolean aBool, String aString) {return a;}",
                INSTANCE_METHOD);
    }

    @Test
    public void testInstanceMethodVarargs() {
        TestUtils.parseVerbose("int foo(int... ints) {return 0;}",
                INSTANCE_METHOD);
    }

    @Test
    public void testStmtScope() {
        TestUtils.parseVerbose("{a; b; c;}", STATEMENT);
    }

    @Test
    public void testStmtEmptyScope() {
        TestUtils.parseVerbose("{}", STATEMENT);
    }

    @Test
    public void testStmtIfElse() {
        TestUtils.parseVerbose("if(a){ifStmt1;ifStmt2;}else{elseStmt1;elseStmt2;}", STATEMENT);
    }

    @Test
    public void testStmtIfElseWithoutBrackets() {
        TestUtils.parseVerbose("if(a)ifStmt;else elseStmt;", STATEMENT);
    }

    @Test
    public void testStmtWhile() {
        TestUtils.parseVerbose("while(a){whileStmt1;whileStmt2;}", STATEMENT);
    }

    @Test
    public void testStmtWhileWithoutBrackets() {
        TestUtils.parseVerbose("while(a)whileStmt1;", STATEMENT);
    }

    @Test
    public void testStmtAssign() {
        TestUtils.parseVerbose("a=b;", STATEMENT);
    }

    @Test
    public void testStmtArrayAssign() {
        TestUtils.parseVerbose("anArray[a]=b;", STATEMENT);
    }

    @Test
    public void testExprTrue() {
        TestUtils.parseVerbose("true", EXPRESSION);
    }

    @Test
    public void testExprFalse() {
        TestUtils.parseVerbose("false", EXPRESSION);
    }

    @Test
    public void testExprThis() {
        TestUtils.parseVerbose("this", EXPRESSION);
    }

    @Test
    public void testExprId() {
        TestUtils.parseVerbose("a", EXPRESSION);
    }

    @Test
    public void testExprIntLiteral() {
        TestUtils.parseVerbose("10", EXPRESSION);
    }

    @Test
    public void testExprParen() {
        TestUtils.parseVerbose("(10)", EXPRESSION);
    }

    @Test
    public void testExprMemberCall() {
        TestUtils.parseVerbose("foo.bar(10, a, true)", EXPRESSION);
    }

    @Test
    public void testExprMemberCallChain() {
        TestUtils.parseVerbose("callee.level1().level2(false, 10).level3(true)", EXPRESSION);
    }

    @Test
    public void testExprLength() {
        TestUtils.parseVerbose("a.length", EXPRESSION);
    }

    @Test
    public void testExprLengthChain() {
        TestUtils.parseVerbose("a.length.length", EXPRESSION);
    }

    @Test
    public void testArrayAccess() {
        TestUtils.parseVerbose("a[10]", EXPRESSION);
    }

    @Test
    public void testArrayAccessChain() {
        TestUtils.parseVerbose("a[10][20]", EXPRESSION);
    }

    @Test
    public void testParenArrayChain() {
        TestUtils.parseVerbose("(a)[10]", EXPRESSION);
    }

    @Test
    public void testCallArrayAccessLengthChain() {
        TestUtils.parseVerbose("callee.foo()[10].length", EXPRESSION);
    }

    @Test
    public void testExprNot() {
        TestUtils.parseVerbose("!true", EXPRESSION);
    }

    @Test
    public void testExprNewArray() {
        TestUtils.parseVerbose("new int[!a]", EXPRESSION);
    }

    @Test
    public void testExprNewClass() {
        TestUtils.parseVerbose("new Foo()", EXPRESSION);
    }

    @Test
    public void testExprMult() {
        TestUtils.parseVerbose("2 * 3", EXPRESSION);
    }

    @Test
    public void testExprDiv() {
        TestUtils.parseVerbose("2 / 3", EXPRESSION);
    }

    @Test
    public void testExprMultChain() {
        TestUtils.parseVerbose("1 * 2 / 3 * 4", EXPRESSION);
    }

    @Test
    public void testExprAdd() {
        TestUtils.parseVerbose("2 + 3", EXPRESSION);
    }

    @Test
    public void testExprSub() {
        TestUtils.parseVerbose("2 - 3", EXPRESSION);
    }

    @Test
    public void testExprAddChain() {
        TestUtils.parseVerbose("1 + 2 - 3 + 4", EXPRESSION);
    }

    @Test
    public void testExprRelational() {
        TestUtils.parseVerbose("1 < 2", EXPRESSION);
    }

    @Test
    public void testExprRelationalChain() {
        TestUtils.parseVerbose("1 < 2 < 3 < 4", EXPRESSION);
    }

    @Test
    public void testExprLogical() {
        TestUtils.parseVerbose("1 && 2", EXPRESSION);
    }

    @Test
    public void testExprLogicalChain() {
        TestUtils.parseVerbose("1 && 2 && 3 && 4", EXPRESSION);
    }

    @Test
    public void testExprChain() {
        TestUtils.parseVerbose("1 && 2 < 3 + 4 - 5 * 6 / 7", EXPRESSION);
    }

    @Test
    public void testExprArrayInit() {
        TestUtils.parseVerbose("[10, 20, 30]", EXPRESSION);
    }


    /*
     OUR GRAMMAR TESTS
     */


    //Class tests


    @Test
    public void testEmptyClass() {
        TestUtils.parseVerbose("class Empty {}");
    }

    @Test
    public void testClassWithFields() {
        TestUtils.parseVerbose("class MyClass { int x; boolean flag; String text; }");
    }


    //Method tests


    @Test
    public void testMethodWithMultipleParameters() {
        TestUtils.parseVerbose("int sum(int a, int b, int c) { return a + b + c; }", INSTANCE_METHOD);
    }

    @Test
    public void testMethodWithLocalVariables() {
        TestUtils.parseVerbose("int compute(int a) { int b; b = 10; return a * b; }", INSTANCE_METHOD);
    }

    //Expression tests


    @Test
    public void testExprComplexMath() {
        TestUtils.parseVerbose("(2 + 3) * 4 / (5 - 1)", EXPRESSION);
    }

    @Test
    public void testExprLogicalMix() {
        TestUtils.parseVerbose("(a < b) && (c + d < e)", EXPRESSION);
    }

    @Test
    public void testExprNestedParen() {
        TestUtils.parseVerbose("((10 + 2) * (3 - 1))", EXPRESSION);
    }

    @Test
    public void testExprMethodCallNoArgs() {
        TestUtils.parseVerbose("foo.bar()", EXPRESSION);
    }


    @Test
    public void testExprArrayLiteralEmpty() {
        TestUtils.parseVerbose("[]", EXPRESSION);
    }

    @Test
    public void testExprArrayLiteralMixed() {
        TestUtils.parseVerbose("[1, 2, a, true, false]", EXPRESSION);
    }
    @Test
    public void testExprNewClassWithMethodCall() {
        TestUtils.parseVerbose("new Foo().bar().baz(10)", EXPRESSION);
    }

    @Test
    public void testExprComplexMethodChain() {
        TestUtils.parseVerbose("obj.method1(10).method2(true, x).method3().method4(3 * 5)", EXPRESSION);
    }
    @Test
    public void testExprArrayMethodChain() {
        TestUtils.parseVerbose("arr[foo(10)].bar().baz[20] + obj.method()", EXPRESSION);
    }
    @Test
    public void testExprMethodArrayLengthLogical() {
        TestUtils.parseVerbose("(obj.foo().length < 10) && obj.bar(5)[2] < 20", EXPRESSION);
    }

    @Test
    public void testExprComplexBinaryPrecedence() {
        TestUtils.parseVerbose("a + b * c - d / (e && f) < g", EXPRESSION);
    }

    //Control flow tests


    @Test
    public void testIfElseNested() {
        TestUtils.parseVerbose("if (x < 0) { if (y < 5) { z = 10; } else { z = 20; } } else{ z=10;}", STATEMENT);
    }

    @Test
    public void testWhileWithComplexCondition() {
        TestUtils.parseVerbose("while (a < 100 && b < 0) { a = a + 1; }", STATEMENT);
    }

    @Test
    public void testNestedWhile() {
        TestUtils.parseVerbose("while (x < 10) { while (y < 5) { y = y + 1; } x = x + 1; }", STATEMENT);
    }

}
