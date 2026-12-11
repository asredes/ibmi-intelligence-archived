package ibmi.intelligence.arch.fixtures;

import ibmi.intelligence.application.catalog.policy.OperationAllowlist.AuthorizedOperation;
import ibmi.intelligence.application.catalog.provider.CatalogQueryProvider;
import ibmi.intelligence.application.catalog.provider.ProviderManifest;
import ibmi.intelligence.application.catalog.response.ProviderResponse;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

/**
 * Clases de proba para as gardas de C2. <b>Nunca se executan</b>: só se examina o seu bytecode. As que deben ser
 * detectadas fan exactamente o que as gardas prohiben; as benignas usan construcións habituais (records, switch con
 * patróns, {@code MethodHandles.lookup()}, reflexión de só lectura) que non deben dar falsos positivos.
 */
public final class AccessFixtures {
    private AccessFixtures() {
    }

    /** Chama o provedor polo tipo da interface, fóra do gateway. */
    public static final class InterfaceBypass {
        ProviderResponse call(CatalogQueryProvider p, AuthorizedOperation t) {
            return p.execute(t);
        }
    }

    /** Implementación propia do provedor. */
    public static final class ConcreteProvider implements CatalogQueryProvider {
        @Override
        public ProviderManifest manifest() {
            return null;
        }

        @Override
        public ProviderResponse execute(AuthorizedOperation operation) {
            return null;
        }
    }

    /** Chama o provedor polo tipo concreto: o propietario da referencia non é a interface, pero si o descritor. */
    public static final class ConcreteBypass {
        ProviderResponse call(ConcreteProvider p, AuthorizedOperation t) {
            return p.execute(t);
        }
    }

    /** Clase con construtor público que fai o papel dunha clase protexida, para probar a garda de construtores. */
    public static final class LookalikeToken {
        public LookalikeToken() {
        }
    }

    /** Constrúe a clase "protexida" fóra das clases permitidas. */
    public static final class LookalikeIntruder {
        Object make() {
            return new LookalikeToken();
        }
    }

    public static final class SetAccessibleUser {
        void open(Constructor<?> c) {
            c.setAccessible(true);
        }
    }

    public static final class TrySetAccessibleUser {
        boolean open(Field f) {
            return f.trySetAccessible();
        }
    }

    public static final class PrivateLookupUser {
        Object open(Class<?> c) throws IllegalAccessException {
            return MethodHandles.privateLookupIn(c, MethodHandles.lookup());
        }
    }

    public static final class UnsafeByName {
        Object load() throws ClassNotFoundException {
            return Class.forName("sun.misc.Unsafe");
        }
    }

    public static final class InternalUnsafeByName {
        Object load() throws ClassNotFoundException {
            return Class.forName("jdk.internal.misc.Unsafe");
        }
    }

    /** Benigno: record (bootstrap ObjectMethods). */
    public record BenignRecord(int a, String b) {
    }

    /** Benigno: switch con patróns, MethodHandles.lookup() e reflexión de só lectura. */
    public static final class BenignReflection {
        int inspect(Object o) {
            MethodHandles.Lookup l = MethodHandles.lookup();
            int n = o.getClass().getDeclaredConstructors().length + o.getClass().getDeclaredFields().length;
            return switch (o) {
                case BenignRecord r -> r.a() + n;
                default -> n + l.lookupModes();
            };
        }
    }

    /** Benigno: enum e switch sobre enum. */
    public enum BenignEnum {
        A,
        B;

        int code() {
            return switch (this) {
                case A -> 1;
                case B -> 2;
            };
        }
    }
}
