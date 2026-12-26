package fantasyserver.brewmaster.kompat;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.anlage.PumpeBlock;
import fantasyserver.brewmaster.anlage.PumpeBlockEntity;
import fantasyserver.brewmaster.antrieb.TriebBlock;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.Ruettelpult;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import fantasyserver.brewmaster.hefe.FangglasBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.function.BiConsumer;

/** Jade zeigt Inhalt und Fortschritt der Geraete. Jade findet und laedt die Klasse selbst. */
@WailaPlugin
public class JadeAnbindung implements IWailaPlugin
{
    @Override
    public void registerClient(final IWailaClientRegistration r)
    {
        r.registerBlockComponent(anzeige("geraet", JadeAnbindung::geraet), GeraetBlock.class);
        r.registerBlockComponent(anzeige("pumpe", (t, b) -> {
            if (b.getBlockEntity() instanceof PumpeBlockEntity p)
            {
                t.add(p.auskunft());
            }
        }), PumpeBlock.class);
        r.registerBlockComponent(anzeige("trieb", (t, b) -> {
            if (b.getBlock() instanceof TriebBlock x)
            {
                t.add(x.auskunft(b.getLevel(), b.getPosition(), b.getBlockState()));
            }
        }), TriebBlock.class);
        r.registerBlockComponent(anzeige("fangglas", (t, b) -> t.add(Component.translatable("jade.brewmaster.fangglas." + b.getBlockState().getValue(FangglasBlock.STAND)))), FangglasBlock.class);
    }

    private static IBlockComponentProvider anzeige(final String name, final BiConsumer<ITooltip, BlockAccessor> zeilen)
    {
        return new IBlockComponentProvider()
        {
            @Override
            public void appendTooltip(final ITooltip t, final BlockAccessor b, final IPluginConfig config)
            {
                zeilen.accept(t, b);
            }

            @Override
            public ResourceLocation getUid()
            {
                return Brewmaster.id(name);
            }
        };
    }

    private static void pult(final ITooltip t, final Ruettelpult r)
    {
        final int n = r.flaschen().size();
        if (n > 0)
        {
            t.add(Component.translatable("jade.brewmaster.pult.flaschen", n));
        }
        if (r.zu() && !r.laeuft())
        {
            t.add(Component.translatable("jade.brewmaster.pult.hefe", Anzeige.zahl(r.tage())));
            t.add(Component.translatable("gui.brewmaster.pult.geruettelt", r.geruettelt(), Sektrechner.RUETTELN));
            if (r.faellig() && !r.angetrieben())
            {
                t.add(Component.translatable("jade.brewmaster.pult.faellig").withStyle(net.minecraft.ChatFormatting.GOLD));
            }
        }
    }

    private static void geraet(final ITooltip t, final BlockAccessor b)
    {
        // Beim Grossgeraet gehoeren alle Bloecke zum Geraet in der Mitte
        final GeraetBlockEntity g = b.getBlock() instanceof GeraetBlock x ? x.geraet(b.getLevel(), b.getPosition(), b.getBlockState()) : null;
        if (g == null)
        {
            return;
        }
        if (g.laeuft())
        {
            t.add(Component.translatable("jade.brewmaster.laeuft", Math.round(g.fortschritt() * 100), Anzeige.zeit(g.restsekunden())));
        }
        if (g instanceof Ruettelpult r)
        {
            pult(t, r);
        }
        else if (g.sud() != null)
        {
            t.add(Component.translatable("jade.brewmaster.portionen", g.portionen()));
            t.addAll(Anzeige.sud(g.sud()));
        }
        else if (g.wasser() > 0)
        {
            t.add(Component.translatable("jade.brewmaster.wasser"));
        }
    }
}
