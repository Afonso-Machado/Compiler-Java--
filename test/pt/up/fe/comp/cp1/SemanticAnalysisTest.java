package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class SemanticAnalysisTest {

    @Test
    public void symbolTable() {

        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/SymbolTable.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varNotDeclared() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VarNotDeclared.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void classNotImported() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ClassNotImported.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void intPlusObject() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntPlusObject.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void boolTimesInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/BoolTimesInt.jmm"));

        TestUtils.mustFail(result);
    }

    @Test
    public void arrayPlusInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayPlusInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayAccessOnInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayAccessOnInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayIndexNotInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayIndexNotInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void assignIntToBool() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/AssignIntToBool.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void objectAssignmentFail() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentFail.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void objectAssignmentPassExtends() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentPassExtends.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void objectAssignmentPassImports() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ObjectAssignmentPassImports.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void intInIfCondition() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IntInIfCondition.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayInWhileCondition() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInWhileCondition.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void callToUndeclaredMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToUndeclaredMethod.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void callToMethodAssumedInExtends() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToMethodAssumedInExtends.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void callToMethodAssumedInImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/CallToMethodAssumedInImport.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void incompatibleArguments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IncompatibleArguments.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void incompatibleReturn() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/IncompatibleReturn.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void assumeArguments() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/AssumeArguments.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varargs() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/Varargs.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varargsWrong() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/VarargsWrong.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayInit() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInit.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void arrayInitWrong1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInitWrong1.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayInitWrong2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ArrayInitWrong2.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void DuplicatedLocalVariable() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/DuplicatedLocalVariable.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void DuplicatedMethods() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/DuplicatedMethods.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void DuplicatedField() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/DuplicatedField.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ThisInStaticMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ThisInStaticMethod.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ImportedClassInstanceMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ImportedClassInstanceMethod.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void SimpleExampleProgram() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/SimpleExampleProgram.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ArrayOperations() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ArrayOperations.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ComplexExpressions() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ComplexExpressions.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void NestedIfElse() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/NestedIfElse.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void NestedMethodCalls() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/NestedMethodCalls.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void RecursiveMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/RecursiveMethod.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void ClassDeclarationImported() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ClassDeclarationImported.jmm"));
        TestUtils.mustFail(result);
    }
    @Test
    public void AssignObjectTypeToInt() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/AssignObjectTypeToInt.jmm"));
        TestUtils.mustFail(result);
    }
    @Test
    public void DuplicatedImportsSamePath() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/DuplicatedImportsSamePath.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void DuplicatedImportsDiffPath() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/DuplicatedImportsDiffPath.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void StringClass() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/StringClass.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MainParamStringArg() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MainParamStringArg.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MainParamNotStringArg() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MainParamNotStringArg.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayDeclaredNotInt() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ArrayDeclaredNotInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayAccessNotInt() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ArrayAccessNotInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void VarDeclMissingImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/VarDeclMissingImport.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ReturnTypeMissingImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ReturnTypeMissingImport.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void NewClassMissingImport() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/NewClassMissingImport.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void CreatedClassInheritanceAssignment() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/CreatedClassInheritanceAssignment.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void VoidAllowedOnlyAsReturnOfMain() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/VoidAllowedOnlyAsReturnOfMain.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void LengthPropertyOnArrays() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/LengthPropertyOnArrays.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void LengthPropertyOnNotArrays() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/LengthPropertyOnNotArrays.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void AcessingOtherProperties() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/AcessingOtherProperties.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void LengthNotKeyWord() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/LengthNotKeyWord.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MainNotKeyWord() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MainNotKeyWord.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MainNotStatic() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MainNotStatic.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void MainReturnsVoid() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MainReturnsVoid.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MainDoesntReturnsVoid() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MainDoesntReturnsVoid.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void MoreThanOneReturn() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/MoreThanOneReturn.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void LoneExpression() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/LoneExpression.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ReturnNotLastStmt() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ReturnNotLastStmt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void TypeCheckOfImportedMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/TypeCheckOfImportedMethod.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ArrayIndexNotInt() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ArrayIndexNotInt.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void NegationOperandNotBool() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/NegationOperandNotBool.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ImportedMethod() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/ImportedMethod.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void DuplicatedParam() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/semanticanalysis/ourtests/DuplicatedParam.jmm"));
        TestUtils.mustFail(result);
    }
}
