package ibmi.intelligence.domain.snapshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import ibmi.intelligence.domain.C5bSnapshots;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Comprobación independente con Node ({@code scripts/canon-v1-independent.js}) do modelo I1-B3 (C5b). Para cada
 * golden de {@code tests/golden/stage-c5b/} e para o JSON que produce Java agora, Node comproba que é canónico byte
 * a byte, recalcula os identificadores de evidencias, diagnósticos e encarnacións, e calcula os mesmos content_hash
 * e manifest_hash. Lanza un proceso local {@code node}, sen rede. Igual que {@link NodeIndependentCanonTest}, só se
 * omite de forma explícita con {@code -Dcanon.node.skip=true}.
 */
class C5bNodeIndependentCanonTest {
    @TempDir
    Path dir;

    private static Path script() {
        return Path.of(System.getProperty("user.dir")).resolve("../../../scripts/canon-v1-independent.js").normalize();
    }

    private static String node(Path workDir, String... args) throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>(List.of("node", script().toString()));
        cmd.addAll(List.of(args));
        Process p;
        try {
            p = new ProcessBuilder(cmd).directory(workDir.toFile()).redirectErrorStream(true).start();
        } catch (IOException e) {
            fail("Non se puido executar 'node'. Instala Node.js ou executa con -Dcanon.node.skip=true (omisión explícita): " + e);
            return null;
        }
        if (!p.waitFor(60, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            fail("node non rematou en 60 s");
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        assertEquals(0, p.exitValue(), "node devolveu erro: " + out);
        return out;
    }

    /**
     * Contrato de serialización I1-B2/I1-B3 escrito á man, sen usar o serializador de Java (MINOR-5). Node le o JSON,
     * comproba os conxuntos exactos de claves, os nulos explícitos e as combinacións de entrega, e imprime un resumo
     * dos valores contractuais que o test compara con valores literais. Sae con código 2 se o contrato non se cumpre.
     */
    static final String CONTRACT_JS = """
            const fs = require('fs');
            const [model, file] = process.argv.slice(2);
            const j = JSON.parse(fs.readFileSync(file, 'utf8'));
            const fail = m => { console.log('CONTRACT: ' + m); process.exit(2); };
            const keys = o => Object.keys(o).sort().join(',');
            const has = (o, k) => Object.prototype.hasOwnProperty.call(o, k);
            const text = v => typeof v === 'string' && v.trim().length > 0;
            const EX_B2 = 'artifactHash,channel,classificationRule,durationMillis,kind,outcome,rowCount,sentText,'
                + 'sqlCode,sqlState,startedAt,warnings';
            const EX_B3 = 'artifactHash,attemptedText,channel,classificationRule,deliveryReport,durationMillis,kind,'
                + 'outcome,rowCount,sentText,sqlCode,sqlState,startedAt,warnings';
            const INT = 'abstentionReason,afterOrdinal,artifactHash,assumptionIds,attemptedText,capability,cause,'
                + 'classificationRule,deliveryReport,detail,objectTypes,operation,parameters,scope,sentText';
            const b3 = model === 'I1-B3';
            if (j.contentModel !== model) fail('contentModel ' + j.contentModel);
            if (b3 !== has(j, 'interruption')) fail('clave interruption presente=' + has(j, 'interruption'));
            const delivery = (e, what, isStep) => {
                if (!['SENT', 'NOT_SENT', 'UNDETERMINED'].includes(e.deliveryReport)) fail(what + ': deliveryReport');
                if (e.deliveryReport === 'SENT') {
                    if (!text(e.sentText) || e.attemptedText !== null) fail(what + ': textos SENT');
                } else {
                    if (e.sentText !== null || !text(e.attemptedText)) fail(what + ': textos non-SENT');
                    if (isStep && (e.outcome !== 'FAILED' || e.sqlState !== null || e.sqlCode !== null
                            || e.rowCount !== null || e.warnings.length !== 0)) fail(what + ': resultado non-SENT');
                }
            };
            const out = [model];
            for (const s of j.steps) {
                const e = s.execution;
                if (e.kind !== 'EXECUTED') continue;
                if (keys(e) !== (b3 ? EX_B3 : EX_B2)) fail('claves do paso ' + s.ordinal + ': ' + keys(e));
                if (!b3) { if (!text(e.sentText)) fail('sentText do paso ' + s.ordinal); continue; }
                delivery(e, 'paso ' + s.ordinal, true);
                out.push(s.ordinal + ':' + e.deliveryReport + ':'
                    + (e.deliveryReport === 'SENT' ? e.sentText : e.attemptedText));
            }
            if (b3) {
                const i = j.interruption;
                if (i === null) {
                    out.push('interruption=null');
                } else {
                    if (keys(i) !== INT) fail('claves da interrupción: ' + keys(i));
                    if (i.cause === 'UNREPRESENTABLE_RESPONSE') {
                        delivery(i, 'interrupción', false);
                        if (!text(i.abstentionReason) || !text(i.classificationRule)) fail('abstención');
                    } else if (!['PROVIDER_FAILURE', 'PROVIDER_CANNOT_SERVE'].includes(i.cause)) {
                        fail('causa ' + i.cause);
                    } else if (i.abstentionReason !== null || i.classificationRule !== null || i.sentText !== null
                            || i.attemptedText !== null || i.artifactHash !== null
                            || i.deliveryReport !== 'UNDETERMINED') {
                        fail('interrupción sen resposta');
                    }
                    const ids = i.assumptionIds;
                    if (JSON.stringify([...new Set(ids)].sort()) !== JSON.stringify(ids)) fail('assumptionIds');
                    const declared = new Set(j.assumptions.map(a => a.id));
                    for (const id of ids) if (!declared.has(id)) fail('suposto non declarado ' + id);
                    if (i.artifactHash !== null) {
                        const a = j.artifacts.find(x => x.hash === i.artifactHash);
                        if (!a) fail('artefacto inexistente');
                        if (i.deliveryReport === 'NOT_SENT' && a.size !== 0) fail('NOT_SENT con bytes');
                    }
                    out.push('interruption=' + i.cause + ':' + i.deliveryReport + ':'
                        + (i.deliveryReport === 'SENT' ? i.sentText : i.attemptedText)
                        + ':artifact=' + (i.artifactHash === null ? 'null' : 'present') + ':cites=' + ids.join('+'));
                }
            }
            console.log(out.join('|'));
            """;

    private static Path contractScript(Path dir) throws IOException {
        Path js = dir.resolve("c5b-contract.js");
        Files.writeString(js, CONTRACT_JS, StandardCharsets.UTF_8);
        return js;
    }

    private static Process start(Path workDir, List<String> cmd) throws IOException {
        try {
            return new ProcessBuilder(cmd).directory(workDir.toFile()).redirectErrorStream(true).start();
        } catch (IOException e) {
            fail("Non se puido executar 'node'. Instala Node.js ou executa con -Dcanon.node.skip=true (omisión explícita): " + e);
            return null;
        }
    }

    /** Executa a comprobación do contrato e devolve {código de saída, saída}. */
    private static String[] contract(Path workDir, String model, Path file) throws IOException, InterruptedException {
        Process p = start(workDir, List.of("node", contractScript(workDir).toString(), model, file.toString()));
        if (!p.waitFor(60, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            fail("node non rematou en 60 s");
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        return new String[] {String.valueOf(p.exitValue()), out};
    }

    private static String contractOk(Path workDir, String model, Path file) throws IOException, InterruptedException {
        String[] r = contract(workDir, model, file);
        assertEquals("0", r[0], file + ": " + r[1]);
        return r[1];
    }

    private Path javaContent(String name, Snapshot s) throws IOException {
        Path f = dir.resolve(name + ".content.json");
        Files.write(f, SnapshotCanonicalForm.contentJson(s.data()).getBytes(StandardCharsets.UTF_8));
        return f;
    }

    @Test
    void theI1B3SerializationContractHoldsIndependentlyOfTheJavaSerializer() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(Boolean.getBoolean("canon.node.skip"),
                "Comprobación independente con Node omitida explicitamente (-Dcanon.node.skip=true)");
        String sent = "SELECT ... (sintético)";
        // Golden I1-B3.
        assertEquals("I1-B3|1:SENT:" + sent + "|2:SENT:" + sent + "|3:NOT_SENT:SELECT ... TLIBA (sintético)"
                        + "|4:UNDETERMINED:SELECT ... TLIBB (sintético)|interruption=null",
                contractOk(dir, "I1-B3", C5bCanonicalGoldenTest.golden("c5b-delivery.content.json")));
        assertEquals("I1-B3|1:SENT:" + sent + "|2:SENT:" + sent + "|3:SENT:" + sent
                        + "|interruption=UNREPRESENTABLE_RESPONSE:SENT:SELECT ... TLIBB (sintético):artifact=present"
                        + ":cites=PV-TEST-01+PV-TEST-R2",
                contractOk(dir, "I1-B3", C5bCanonicalGoldenTest.golden("c5b-interrupted.content.json")));
        assertEquals("I1-B3|1:SENT:" + sent + "|interruption=UNREPRESENTABLE_RESPONSE:SENT:SELECT ... bibliotecas"
                        + " (sintético):artifact=null:cites=",
                contractOk(dir, "I1-B3", C5bCanonicalGoldenTest.golden("c5b-not-preserved.content.json")));
        // Saída de Java para as interrupcións non-SENT e sen resposta (MINOR-6).
        String prefix = "I1-B3|1:SENT:" + sent + "|2:SENT:" + sent + "|interruption=";
        assertEquals(prefix + "UNREPRESENTABLE_RESPONSE:NOT_SENT:SELECT ... TLIBB (sintético):artifact=present"
                        + ":cites=PV-TEST-R2",
                contractOk(dir, "I1-B3", javaContent("ns", C5bInterruptionContractTest.notSentWithEmptyArtifact())));
        assertEquals(prefix + "UNREPRESENTABLE_RESPONSE:UNDETERMINED:SELECT ... TLIBB (sintético):artifact=present"
                        + ":cites=PV-TEST-R2",
                contractOk(dir, "I1-B3", javaContent("un", C5bInterruptionContractTest.undeterminedWithPartialBytes())));
        assertEquals(prefix + "PROVIDER_FAILURE:UNDETERMINED:null:artifact=null:cites=",
                contractOk(dir, "I1-B3", javaContent("pf", C5bInterruptionContractTest.providerFailure())));
        assertEquals(prefix + "UNREPRESENTABLE_RESPONSE:NOT_SENT:SELECT ... TLIBB (sintético):artifact=null:cites=",
                contractOk(dir, "I1-B3", javaContent("ne", C5bInterruptionContractTest.notPreservedEmpty())));
        // I1-B2: sen clave interruption nin campos de entrega.
        for (String name : List.of("domain-fixture", "domain-fixture-extended", "domain-fixture-unconfirmed")) {
            Path golden = Path.of(System.getProperty("user.dir"))
                    .resolve("../../../tests/golden/stage-b/" + name + ".content.json").normalize();
            assertEquals("I1-B2", contractOk(dir, "I1-B2", golden), name);
        }
    }

    @Test
    void theContractCheckDetectsPlausibleSerializationErrors() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(Boolean.getBoolean("canon.node.skip"),
                "Comprobación independente con Node omitida explicitamente (-Dcanon.node.skip=true)");
        String delivery = Files.readString(C5bCanonicalGoldenTest.golden("c5b-delivery.content.json"),
                StandardCharsets.UTF_8);
        String interrupted = Files.readString(C5bCanonicalGoldenTest.golden("c5b-interrupted.content.json"),
                StandardCharsets.UTF_8);
        String[][] mutations = {
            {delivery.replace("\"interruption\":null,", ""), "clave interruption"},
            {delivery.replaceFirst("\"attemptedText\":null,", ""), "claves do paso 1"},
            {delivery.replace("\"attemptedText\":\"SELECT ... TLIBA (sintético)\"", "\"attemptedText\":null"),
                "paso 3: textos non-SENT"},
            {delivery.replace("\"deliveryReport\":\"NOT_SENT\"", "\"deliveryReport\":\"SENT\""), "paso 3: textos SENT"},
            {interrupted.replace("\"attemptedText\":null,\"capability\"", "\"capability\""),
                "claves da interrupción"},
            {interrupted.replace("\"deliveryReport\":\"SENT\",\"detail\"", "\"deliveryReport\":\"NOT_SENT\",\"detail\""),
                "interrupción: textos non-SENT"},
        };
        for (int k = 0; k < mutations.length; k++) {
            assertTrue(!mutations[k][0].equals(delivery) && !mutations[k][0].equals(interrupted),
                    "a mutación " + k + " non cambiou nada");
            Path f = dir.resolve("mutated-" + k + ".json");
            Files.writeString(f, mutations[k][0], StandardCharsets.UTF_8);
            String[] r = contract(dir, "I1-B3", f);
            assertEquals("2", r[0], "a mutación " + k + " non se detectou: " + r[1]);
            assertTrue(r[1].contains(mutations[k][1]), "mutación " + k + ": " + r[1]);
        }
        // Un contido I1-B3 non pasa como I1-B2 nin ao revés.
        assertEquals("2", contract(dir, "I1-B2", C5bCanonicalGoldenTest.golden("c5b-delivery.content.json"))[0]);
    }

    @Test
    void nodeAgreesWithJavaOnTheI1B3GoldenAndFixtures() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(Boolean.getBoolean("canon.node.skip"),
                "Comprobación independente con Node omitida explicitamente (-Dcanon.node.skip=true)");
        String[] names = {"c5b-delivery", "c5b-interrupted", "c5b-not-preserved"};
        Snapshot[] fixtures = {
            C5bSnapshots.delivery("snap-c5b-d", "run-c5b-d", CanonicalContentGoldenTest.T),
            C5bSnapshots.interrupted("snap-c5b-i", "run-c5b-i", CanonicalContentGoldenTest.T),
            C5bSnapshots.notPreserved("snap-c5b-n", "run-c5b-n", CanonicalContentGoldenTest.T)
        };
        for (int i = 0; i < names.length; i++) {
            Snapshot s = fixtures[i];
            Path goldenContent = C5bCanonicalGoldenTest.golden(names[i] + ".content.json");
            Path goldenManifest = C5bCanonicalGoldenTest.golden(names[i] + ".manifest.json");
            assertEquals(s.contentHash().hex(), node(dir, "verify-content", goldenContent.toString()), names[i]);
            assertEquals(s.manifestHash().hex(), node(dir, "file", goldenManifest.toString(), "MANIFEST-V1"), names[i]);
            Path content = dir.resolve("content-" + i + ".json");
            Files.write(content, SnapshotCanonicalForm.contentJson(s.data()).getBytes(StandardCharsets.UTF_8));
            assertEquals(s.contentHash().hex(), node(dir, "verify-content", content.toString()), names[i]);
        }
    }
}
