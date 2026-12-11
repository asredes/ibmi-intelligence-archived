package ibmi.intelligence.application.catalog.policy;

import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.domain.common.DataOrigin;
import ibmi.intelligence.domain.common.Require;
import ibmi.intelligence.domain.system.ConnectionProfile;

/**
 * Datos cos que se decide a autorización: o perfil (modo e bibliotecas permitidas), o manifesto do provedor e a orixe
 * da execución. Non inclúe resultados de ningunha operación: a enumeración de bibliotecas non pode influír na
 * autorización.
 */
public record AuthorizationContext(ConnectionProfile profile, ProviderManifest manifest, DataOrigin runOrigin) {
    public AuthorizationContext {
        Require.notNull(profile, "profile");
        Require.notNull(manifest, "manifest");
        Require.notNull(runOrigin, "runOrigin");
    }
}
