package fantasyserver.brewmaster;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Einstellungen des Servers. Alle Werte der Zutaten, Sorten und Wirkungen stehen im Datapack. */
public final class Config
{
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.DoubleValue ZEITFAKTOR = B.comment("Dauer aller Vorgaenge in den Geraeten. 1 = normal, 0.5 = halb so lang")
            .defineInRange("zeitfaktor", 1.0, 0.01, 10);
    public static final ModConfigSpec.BooleanValue RAUSCH = B.comment("Alkohol macht betrunken (Effekt der Brauerei). Deren eigene Einstellung gilt zusaetzlich")
            .define("rausch", true);
    public static final ModConfigSpec SPEC = B.build();

    private Config()
    {
    }

    /** Dauer in Ticks nach Zeitfaktor. */
    public static int ticks(final double ticks)
    {
        return (int) Math.max(1, Math.round(ticks * (SPEC.isLoaded() ? ZEITFAKTOR.get() : 1)));
    }
}
