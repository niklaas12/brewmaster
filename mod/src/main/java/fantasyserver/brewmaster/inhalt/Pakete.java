package fantasyserver.brewmaster.inhalt;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.geraet.GeraetMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Netzwerkpakete. */
public final class Pakete
{
    private Pakete()
    {
    }

    /** Was der Spieler im offenen Geraetemenue tut. Gilt immer fuer das Geraet, dessen Menue auf dem Server offen ist. */
    public record Geraetewahl(int aktion, int wert, String text) implements CustomPacketPayload
    {
        /** aktion ab 0 ist die Nummer des Reglers. */
        public static final int START = -1;
        public static final int NAME = -2;
        public static final int KNOPF = -3;
        public static final Type<Geraetewahl> TYPE = new Type<>(Brewmaster.id("geraetewahl"));
        public static final StreamCodec<ByteBuf, Geraetewahl> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Geraetewahl::aktion, ByteBufCodecs.VAR_INT, Geraetewahl::wert,
                ByteBufCodecs.stringUtf8(64), Geraetewahl::text, Geraetewahl::new);

        @Override
        public Type<Geraetewahl> type()
        {
            return TYPE;
        }
    }

    /** Oeffnet das Braubuch mit dem Wissen des Spielers. */
    public record Buch(Wissen wissen) implements CustomPacketPayload
    {
        public static final Type<Buch> TYPE = new Type<>(Brewmaster.id("buch"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Buch> CODEC = ByteBufCodecs.fromCodecWithRegistries(Wissen.CODEC).map(Buch::new, Buch::wissen);

        @Override
        public Type<Buch> type()
        {
            return TYPE;
        }
    }

    public static void register(final RegisterPayloadHandlersEvent e)
    {
        final PayloadRegistrar r = e.registrar("1");
        r.playToServer(Geraetewahl.TYPE, Geraetewahl.CODEC, (p, ctx) -> {
            if (ctx.player() instanceof ServerPlayer s)
            {
                waehle(s, p);
            }
        });
        r.playToClient(Buch.TYPE, Buch.CODEC, (p, ctx) -> fantasyserver.brewmaster.client.BuchOeffner.oeffne(p.wissen()));
    }

    public static void waehle(final ServerPlayer s, final Geraetewahl p)
    {
        if (!(s.containerMenu instanceof GeraetMenu m) || !m.stillValid(s))
        {
            return;
        }
        switch (p.aktion())
        {
            case Geraetewahl.START ->
            {
                final String grund = m.geraet().hindernis();
                if (grund != null)
                {
                    s.displayClientMessage(Component.translatable("hindernis.brewmaster." + grund), true);
                }
                else
                {
                    // Eine Zugabe ins Reifefass aendert nichts daran, wer das Bier gebraut hat
                    m.geraet().starte(m.geraet() instanceof fantasyserver.brewmaster.geraet.Reifefass ? null : s);
                }
            }
            case Geraetewahl.NAME -> m.geraet().benenne(p.text());
            case Geraetewahl.KNOPF -> m.geraet().knopf(p.wert(), s);
            default -> m.geraet().stelle(p.aktion(), p.wert());
        }
    }
}
