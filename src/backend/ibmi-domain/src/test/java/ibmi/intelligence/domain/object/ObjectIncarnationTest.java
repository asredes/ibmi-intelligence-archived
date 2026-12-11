package ibmi.intelligence.domain.object;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.system.SystemId;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** INV-OI-1..INV-OI-4 (reforzada na Etapa B′) e as regras de B5.2. */
class ObjectIncarnationTest {
    private static final SystemId SYS = new SystemId("SYN-TEST-01");
    private static final ObjectKey PGM = new ObjectKey(SYS, ObjectKey.SYSBAS, "TLIBA", "PGM001", "*PGM");
    private static final String T1 = "2026-01-01-10.00.00.000000";

    private static TreeMap<String, ObservedValue> attrs(ObservedValue created) {
        TreeMap<String, ObservedValue> m = new TreeMap<>();
        m.put("OBJNAME", ObservedValue.present("PGM001"));
        if (created != null) {
            m.put("OBJCREATED", created);
        }
        return m;
    }

    @Test
    void invOi2DifferentCreationDatesAreDifferentIncarnations() {
        ObjectIncarnation a = new ObjectIncarnation.Known(PGM, T1);
        ObjectIncarnation b = new ObjectIncarnation.Known(PGM, "2026-03-01-10.00.00.000000");
        assertFalse(a.sameCandidateAs(b));
        assertNotEquals(a.incarnationId(), b.incarnationId());
    }

    @Test
    void invOi3SameDateIsSameCandidateIncarnation() {
        ObjectIncarnation a = new ObjectIncarnation.Known(PGM, T1);
        ObjectIncarnation b = new ObjectIncarnation.Known(PGM, T1);
        assertTrue(a.sameCandidateAs(b));
        assertEquals(a.incarnationId(), b.incarnationId());
    }

    @Test
    void invOi4UnknownIncarnationIsNeverGrouped() {
        ObjectIncarnation u1 = new ObjectIncarnation.Unknown(PGM, 4, 0);
        ObjectIncarnation u2 = new ObjectIncarnation.Unknown(PGM, 7, 0);
        ObjectIncarnation k = new ObjectIncarnation.Known(PGM, T1);
        assertFalse(u1.sameCandidateAs(u2));
        assertFalse(u1.sameCandidateAs(u1));
        assertFalse(u1.sameCandidateAs(k));
        assertFalse(k.sameCandidateAs(u1));
        assertNotEquals(u1.incarnationId(), u2.incarnationId());
    }

    @Test
    void invOi4KnownIncarnationMustMatchAPresentDateColumn() {
        // Válido
        new ObjectObservation(4, 0, PGM, new ObjectIncarnation.Known(PGM, T1), attrs(ObservedValue.present(T1)), "OBJCREATED", "ev:x");
        // Sen columna declarada
        assertEquals("INV-OI-4", assertThrows(InvariantViolationException.class, () -> new ObjectObservation(4, 0, PGM,
                new ObjectIncarnation.Known(PGM, T1), attrs(ObservedValue.present(T1)), null, "ev:x")).invariant());
        // Columna NULL
        assertEquals("INV-OI-4", assertThrows(InvariantViolationException.class, () -> new ObjectObservation(4, 0, PGM,
                new ObjectIncarnation.Known(PGM, T1), attrs(ObservedValue.sqlNull()), "OBJCREATED", "ev:x")).invariant());
        // Valor distinto
        assertEquals("INV-OI-4", assertThrows(InvariantViolationException.class, () -> new ObjectObservation(4, 0, PGM,
                new ObjectIncarnation.Known(PGM, T1), attrs(ObservedValue.present("outro")), "OBJCREATED", "ev:x")).invariant());
        // Columna declarada pero inexistente
        assertEquals("INV-OI-4", assertThrows(InvariantViolationException.class, () -> new ObjectObservation(4, 0, PGM,
                new ObjectIncarnation.Known(PGM, T1), attrs(null), "OBJCREATED", "ev:x")).invariant());
    }

    @Test
    void invOi4UnknownIncarnationCannotIgnoreAPresentDate() {
        assertEquals("INV-OI-4", assertThrows(InvariantViolationException.class, () -> new ObjectObservation(4, 0, PGM,
                new ObjectIncarnation.Unknown(PGM, 4, 0), attrs(ObservedValue.present(T1)), "OBJCREATED", "ev:x")).invariant());
        // NULL, COLUMN_ABSENT e columna non ofrecida pola canle son válidos para UNKNOWN.
        new ObjectObservation(4, 0, PGM, new ObjectIncarnation.Unknown(PGM, 4, 0), attrs(ObservedValue.sqlNull()), "OBJCREATED", "ev:x");
        new ObjectObservation(4, 0, PGM, new ObjectIncarnation.Unknown(PGM, 4, 0), attrs(ObservedValue.columnAbsent()), "OBJCREATED", "ev:x");
        new ObjectObservation(4, 0, PGM, new ObjectIncarnation.Unknown(PGM, 4, 0), attrs(null), null, "ev:x");
    }

    @Test
    void sameNameInTwoLibrariesAreTwoObjects() {
        ObjectKey other = new ObjectKey(SYS, ObjectKey.SYSBAS, "TLIBB", "PGM001", "*PGM");
        assertNotEquals(PGM, other);
        assertFalse(new ObjectIncarnation.Known(PGM, "t").sameCandidateAs(new ObjectIncarnation.Known(other, "t")));
    }

    @Test
    void observationIncarnationMustBelongToItsKeyAndUnknownToItsRow() {
        ObjectKey other = new ObjectKey(SYS, ObjectKey.SYSBAS, "TLIBB", "PGM001", "*PGM");
        InvariantViolationException e = assertThrows(InvariantViolationException.class, () -> new ObjectObservation(
                4, 0, PGM, new ObjectIncarnation.Known(other, T1), attrs(ObservedValue.present(T1)), "OBJCREATED", "ev:x"));
        assertEquals("INV-OI-1", e.invariant());
        InvariantViolationException e2 = assertThrows(InvariantViolationException.class, () -> new ObjectObservation(
                4, 0, PGM, new ObjectIncarnation.Unknown(PGM, 4, 1), attrs(null), null, "ev:x"));
        assertEquals("INV-OI-4", e2.invariant());
    }

    @Test
    void libraryIsAnObjectOfTypeLibInQsysWithExplicitNamespace() {
        ObjectKey lib = ObjectKey.library(SYS, ObjectKey.SYSBAS, "TLIBA");
        assertTrue(lib.isLibrary());
        assertTrue(lib.inSysbas());
        assertEquals("QSYS", lib.library());
        assertEquals("*LIB", lib.type());
        assertFalse(PGM.isLibrary());
        assertFalse(ObjectKey.library(SYS, "IASP1", "TLIBI").inSysbas());
        assertThrows(InvariantViolationException.class, () -> ObjectKey.library(SYS, null, "TLIBA"));
    }

    @Test
    void observedValueKindsAreDistinct() {
        assertThrows(InvariantViolationException.class, () -> new ObservedValue(ObservedValue.Kind.NULL, "x"));
        assertNotEquals(ObservedValue.sqlNull(), ObservedValue.columnAbsent());
        assertNotEquals(ObservedValue.present(""), ObservedValue.sqlNull());
    }
}
