package ibmi.intelligence.application.catalog;

import static ibmi.intelligence.application.catalog.CatalogFixtures.PROVIDER_ID;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labContext;
import static ibmi.intelligence.application.catalog.CatalogFixtures.labProfile;
import static ibmi.intelligence.application.catalog.CatalogFixtures.manifest;
import static ibmi.intelligence.application.catalog.CatalogFixtures.profile;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ibmi.intelligence.application.catalog.operation.CatalogOperation;
import ibmi.intelligence.application.catalog.operation.ListLibraries;
import ibmi.intelligence.application.catalog.operation.ListObjects;
import ibmi.intelligence.application.catalog.operation.OperationKind;
import ibmi.intelligence.application.catalog.operation.SystemIdentity;
import ibmi.intelligence.application.catalog.operation.SystemProfileProbe;
import ibmi.intelligence.application.catalog.policy.AuthorizationContext;
import ibmi.intelligence.application.catalog.policy.AuthorizationDecision;
import ibmi.intelligence.application.catalog.policy.ModePolicy;
import ibmi.intelligence.application.catalog.policy.OperationAllowlist;
import ibmi.intelligence.application.catalog.policy.OperationClassification;
import ibmi.intelligence.application.catalog.policy.PreExecutionRejection;
import ibmi.intelligence.application.catalog.policy.PreExecutionRejection.ProviderIncompatibleWithProfile.Mismatch;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.InvariantViolationException;
import ibmi.intelligence.domain.coverage.ObjectTypeSelection;
import ibmi.intelligence.domain.system.PolicyRule;
import ibmi.intelligence.domain.system.ProfileMode;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** C2-D6, C2-D7 e C2-D8: táboa de modos, igualdade literal das bibliotecas e orde de avaliación. */
class OperationAllowlistTest {
    private final OperationAllowlist allowlist = new OperationAllowlist();

    private static List<CatalogOperation> fourOperations() {
        return List.of(new SystemIdentity(), new SystemProfileProbe(), new ListLibraries(),
                new ListObjects("TLIBA", ObjectTypeSelection.allTypes()));
    }

    private static PreExecutionRejection rejection(AuthorizationDecision d) {
        return assertInstanceOf(AuthorizationDecision.Rejected.class, d).reason();
    }

    @Test
    void labPermitsTheFourOperationsAndRecordsTheAllowlistVersion() {
        for (CatalogOperation op : fourOperations()) {
            AuthorizationDecision d = allowlist.evaluate(op, labContext());
            AuthorizationDecision.Permitted p = assertInstanceOf(AuthorizationDecision.Permitted.class, d);
            assertEquals(OperationAllowlist.VERSION, p.allowlistVersion());
            assertEquals("ALLOWLIST-I1-V1", allowlist.version());
            assertEquals(OperationClassification.Effect.E0, p.classification().effect());
            assertEquals(OperationClassification.Label.INFERRED, p.classification().label());
        }
    }

    @Test
    void strictReadOnlyPermitsNoneOfTheFourOperations() {
        AuthorizationContext strict = new AuthorizationContext(profile(ProfileMode.STRICT_READ_ONLY, PROVIDER_ID,
                "TLIBA"), manifest(), DataOrigin.SYNTHETIC);
        for (CatalogOperation op : fourOperations()) {
            PreExecutionRejection r = rejection(allowlist.evaluate(op, strict));
            PreExecutionRejection.OperationNotPermittedInMode m =
                    assertInstanceOf(PreExecutionRejection.OperationNotPermittedInMode.class, r);
            assertEquals(ProfileMode.STRICT_READ_ONLY, m.mode());
            assertEquals(op.kind(), m.kind());
            assertEquals(PreExecutionRejection.Category.AUTHORIZATION, r.category());
        }
    }

    @Test
    void modeRuleFollowsB63AndInferredIsNotEnoughForStrict() {
        for (OperationKind k : OperationKind.values()) {
            assertEquals(OperationClassification.Label.INFERRED, ModePolicy.classification(k).label());
            assertTrue(ModePolicy.permits(ProfileMode.LAB, k));
            assertFalse(ModePolicy.permits(ProfileMode.STRICT_READ_ONLY, k));
        }
        OperationClassification inferred = new OperationClassification(OperationClassification.Effect.E0,
                OperationClassification.Label.INFERRED, "x");
        OperationClassification documented = new OperationClassification(OperationClassification.Effect.E0,
                OperationClassification.Label.DOC_CONFIRMED, "x");
        OperationClassification e1 = new OperationClassification(OperationClassification.Effect.E1,
                OperationClassification.Label.DOC_CONFIRMED, "x");
        assertFalse(ModePolicy.permits(ProfileMode.STRICT_READ_ONLY, inferred));
        assertTrue(ModePolicy.permits(ProfileMode.STRICT_READ_ONLY, documented));
        assertFalse(ModePolicy.permits(ProfileMode.STRICT_READ_ONLY, e1));
        assertFalse(ModePolicy.permits(ProfileMode.LAB, e1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"tliba", "TLIB", "TLIBAX", "TLIBA ", " TLIBA", "TLIBX"})
    void libraryAuthorizationIsExactLiteralEquality(String library) {
        AuthorizationDecision d = allowlist.evaluate(new ListObjects(library, ObjectTypeSelection.allTypes()),
                labContext());
        AuthorizationDecision.LibraryNotAllowed n = assertInstanceOf(AuthorizationDecision.LibraryNotAllowed.class, d);
        assertEquals(PolicyRule.ALLOWED_LIBRARIES, n.rule());
        assertEquals(OperationAllowlist.VERSION, n.allowlistVersion());
        assertTrue(n.detail().contains(library));
    }

    @Test
    void allAndListSelectionsArePermittedOnAnAllowedLibrary() {
        assertInstanceOf(AuthorizationDecision.Permitted.class, allowlist.evaluate(
                new ListObjects("TLIBB", ObjectTypeSelection.allTypes()), labContext()));
        assertInstanceOf(AuthorizationDecision.Permitted.class, allowlist.evaluate(
                new ListObjects("TLIBB", ObjectTypeSelection.of("*PGM", "*SRVPGM")), labContext()));
    }

    @Test
    void anUnusualNameThatIsLiterallyAllowedIsNotRejectedByANameRule() {
        AuthorizationContext ctx = new AuthorizationContext(profile(ProfileMode.LAB, PROVIDER_ID, "tlib.x"),
                manifest(), DataOrigin.SYNTHETIC);
        assertInstanceOf(AuthorizationDecision.Permitted.class,
                allowlist.evaluate(new ListObjects("tlib.x", ObjectTypeSelection.of("*pgm")), ctx));
    }

    @Test
    void configurationMismatchesAreConfigurationErrors() {
        AuthorizationContext otherProvider = new AuthorizationContext(profile(ProfileMode.LAB, "other-provider",
                "TLIBA"), manifest(), DataOrigin.SYNTHETIC);
        AuthorizationContext otherContract = new AuthorizationContext(labProfile(), manifest(PROVIDER_ID, "1",
                "CATALOG-CONTRACT-V0", DataOrigin.SYNTHETIC, EnumSet.allOf(OperationKind.class)), DataOrigin.SYNTHETIC);
        AuthorizationContext otherOrigin = new AuthorizationContext(labProfile(), manifest(), DataOrigin.REAL);
        assertMismatch(Mismatch.PROVIDER_ID, otherProvider);
        assertMismatch(Mismatch.CONTRACT_VERSION, otherContract);
        assertMismatch(Mismatch.DATA_ORIGIN, otherOrigin);
    }

    private void assertMismatch(Mismatch expected, AuthorizationContext ctx) {
        for (CatalogOperation op : fourOperations()) {
            PreExecutionRejection r = rejection(allowlist.evaluate(op, ctx));
            assertEquals(expected, assertInstanceOf(PreExecutionRejection.ProviderIncompatibleWithProfile.class, r)
                    .mismatch());
            assertEquals(PreExecutionRejection.Category.CONFIGURATION, r.category());
        }
    }

    @Test
    void undeclaredOperationIsAnIncompatibility() {
        AuthorizationContext ctx = new AuthorizationContext(labProfile(), manifest(PROVIDER_ID, "1",
                ibmi.intelligence.application.catalog.provider.CatalogContract.VERSION, DataOrigin.SYNTHETIC,
                EnumSet.of(OperationKind.LIST_LIBRARIES)), DataOrigin.SYNTHETIC);
        PreExecutionRejection r = rejection(allowlist.evaluate(new SystemIdentity(), ctx));
        assertEquals(PreExecutionRejection.Category.INCOMPATIBILITY, r.category());
        assertInstanceOf(AuthorizationDecision.Permitted.class, allowlist.evaluate(new ListLibraries(), ctx));
    }

    @Test
    void evaluationOrderIsConfigurationStructureModeDeclarationLibrary() {
        ListObjects blank = new ListObjects(" ", ObjectTypeSelection.allTypes());
        // 1 antes de 2: provedor incorrecto e parámetro inválido → configuración.
        AuthorizationContext wrongProvider = new AuthorizationContext(profile(ProfileMode.LAB, "other-provider",
                "TLIBA"), manifest(), DataOrigin.SYNTHETIC);
        assertEquals(PreExecutionRejection.Category.CONFIGURATION,
                rejection(allowlist.evaluate(blank, wrongProvider)).category());
        // 2 antes de 3: parámetro inválido en modo estrito → validación.
        AuthorizationContext strict = new AuthorizationContext(profile(ProfileMode.STRICT_READ_ONLY, PROVIDER_ID,
                "TLIBA"), manifest(), DataOrigin.SYNTHETIC);
        assertEquals(PreExecutionRejection.Category.VALIDATION, rejection(allowlist.evaluate(blank, strict)).category());
        // 3 antes de 4: modo estrito e operación non declarada → autorización.
        AuthorizationContext strictUndeclared = new AuthorizationContext(strict.profile(), manifest(PROVIDER_ID, "1",
                ibmi.intelligence.application.catalog.provider.CatalogContract.VERSION, DataOrigin.SYNTHETIC,
                EnumSet.of(OperationKind.LIST_LIBRARIES)), DataOrigin.SYNTHETIC);
        assertEquals(PreExecutionRejection.Category.AUTHORIZATION, rejection(allowlist.evaluate(
                new ListObjects("TLIBA", ObjectTypeSelection.allTypes()), strictUndeclared)).category());
        // 4 antes de 5: non declarada nunha biblioteca non permitida → incompatibilidade, non POLICY.
        AuthorizationContext labUndeclared = new AuthorizationContext(labProfile(), strictUndeclared.manifest(),
                DataOrigin.SYNTHETIC);
        assertEquals(PreExecutionRejection.Category.INCOMPATIBILITY, rejection(allowlist.evaluate(
                new ListObjects("TLIBX", ObjectTypeSelection.allTypes()), labUndeclared)).category());
    }

    @Test
    void evaluationIsPure() {
        ListObjects op = new ListObjects("TLIBX", ObjectTypeSelection.allTypes());
        assertEquals(allowlist.evaluate(op, labContext()), allowlist.evaluate(op, labContext()));
        assertEquals(allowlist.evaluate(op, labContext()), new OperationAllowlist().evaluate(op, labContext()));
    }

    @Test
    void libraryNotAllowedOnlyCarriesTheAllowedLibrariesRule() {
        assertThrows(InvariantViolationException.class, () -> new AuthorizationDecision.LibraryNotAllowed(
                new ListObjects("TLIBX", ObjectTypeSelection.allTypes()), null, "x", OperationAllowlist.VERSION));
    }
}
