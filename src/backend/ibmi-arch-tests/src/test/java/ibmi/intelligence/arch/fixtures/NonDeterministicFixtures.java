package ibmi.intelligence.arch.fixtures;

import java.time.Clock;
import java.time.Instant;
import java.util.Random;
import java.util.UUID;

/**
 * Clases de proba para a garda de determinismo de C4. <b>Nunca se executan</b>: só se examina o seu bytecode.
 */
public final class NonDeterministicFixtures {
    private NonDeterministicFixtures() {
    }

    public static final class UsesUuid {
        String id() {
            return UUID.randomUUID().toString();
        }
    }

    public static final class UsesRandom {
        int n() {
            return new Random().nextInt();
        }
    }

    public static final class UsesInstantNow {
        Instant at() {
            return Instant.now();
        }
    }

    public static final class UsesCurrentTimeMillis {
        long at() {
            return System.currentTimeMillis();
        }
    }

    public static final class UsesClock {
        Instant at(Clock c) {
            return c.instant();
        }
    }

    /** Benigno: usa un instante recibido, non a hora actual. */
    public static final class BenignInstant {
        long plus(Instant received) {
            return received.plusSeconds(1).getEpochSecond();
        }
    }
}
