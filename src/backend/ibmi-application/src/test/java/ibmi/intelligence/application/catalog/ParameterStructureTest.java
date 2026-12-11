package ibmi.intelligence.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.policy.ParameterStructure;
import ibmi.intelligence.application.catalog.policy.PreExecutionRejection;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.query.IbmiNameRule;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/** C2-D7 modificada: a estrutura dos parámetros é independente de IbmiNameRule. */
class ParameterStructureTest {

    @ParameterizedTest
    @ValueSource(strings = {"TLIBA", "tliba", "\"Quoted Lib\"", "A.B", "NOMEMOITOLONGODEBIBLIOTECA", "ÑANDÚ",
        "😀", " TLIBA"})
    void unusualButRepresentableNamesAreStructurallyValid(String name) {
        assertEquals(Optional.empty(), ParameterStructure.problem(name));
    }

    @Test
    void structureDoesNotDependOnTheAbsenceNameRule() {
        // IbmiNameRule (D-9) rexeita estes nomes; a estrutura acéptaos. IbmiNameRule non se amplía nin se usa aquí.
        for (String name : new String[] {"tliba", "\"Quoted Lib\"", "A.B", "NOMEMOITOLONGO"}) {
            assertFalse(IbmiNameRule.validName(name), name);
            assertTrue(ParameterStructure.problem(name).isEmpty(), name);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\u0000", "A\u001FB", "A\u007F", "\uD800", "A\uDC00B", "\uD800A"})
    void unrepresentableValuesAreRejected(String value) {
        assertTrue(ParameterStructure.problem(value).isPresent(), "debería rexeitarse: " + value.length());
    }

    @Test
    void nullIsRejected() {
        assertTrue(ParameterStructure.problem(null).isPresent());
    }

    @Test
    void checkReportsTheParameterAndTheRule() {
        PreExecutionRejection.InvalidParameter lib = ParameterStructure.check(
                new ListObjects(" ", ObjectTypeSelection.allTypes())).orElseThrow();
        assertEquals("library", lib.parameter());
        assertTrue(lib.detail().startsWith(ParameterStructure.RULE_ID));
        assertEquals(PreExecutionRejection.Category.VALIDATION, lib.category());
        PreExecutionRejection.InvalidParameter type = ParameterStructure.check(
                new ListObjects("TLIBA", ObjectTypeSelection.of("*PG\u0001M"))).orElseThrow();
        assertEquals("types", type.parameter());
        assertTrue(ParameterStructure.check(new ListObjects("tliba", ObjectTypeSelection.of("*pgm"))).isEmpty());
        assertTrue(ParameterStructure.check(new ListLibraries()).isEmpty());
    }
}
