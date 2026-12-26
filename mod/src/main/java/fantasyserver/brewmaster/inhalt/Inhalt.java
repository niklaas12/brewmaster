package fantasyserver.brewmaster.inhalt;

import com.mojang.serialization.Codec;
import fantasyserver.botanik.Botanik;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.anlage.GrossGeraetBlock;
import fantasyserver.brewmaster.anlage.KesselblechBlock;
import fantasyserver.brewmaster.anlage.PumpeBlock;
import fantasyserver.brewmaster.anlage.PumpeBlockEntity;
import fantasyserver.brewmaster.anlage.RohrBlock;
import fantasyserver.brewmaster.anlage.VentilBlock;
import fantasyserver.brewmaster.antrieb.GetriebeBlock;
import fantasyserver.brewmaster.antrieb.StirlingBlock;
import fantasyserver.brewmaster.antrieb.TriebBlockEntity;
import fantasyserver.brewmaster.antrieb.WasserradBlock;
import fantasyserver.brewmaster.antrieb.WelleBlock;
import fantasyserver.brewmaster.braubuch.BraubuchItem;
import fantasyserver.brewmaster.braubuch.RezeptkarteItem;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Brennblase;
import fantasyserver.brewmaster.geraet.Darre;
import fantasyserver.brewmaster.geraet.Gaerbottich;
import fantasyserver.brewmaster.geraet.GeraetArt;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.GeraetMenu;
import fantasyserver.brewmaster.geraet.Kelter;
import fantasyserver.brewmaster.geraet.Maischbottich;
import fantasyserver.brewmaster.geraet.Malztenne;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.Ruettelpult;
import fantasyserver.brewmaster.geraet.RuettelpultBlock;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.geraet.Sudkessel;
import fantasyserver.brewmaster.getraenk.BierBlock;
import fantasyserver.brewmaster.getraenk.BierBlockEntity;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.getraenk.Nachwirkung;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.hefe.FangglasBlock;
import fantasyserver.brewmaster.hefe.HefeItem;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.WareItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Alles, was fest im Spiel registriert ist. Sorten, Zutaten, Hefen, Stile und Wirkungen stehen dagegen in {@link Register}. */
public final class Inhalt
{
    private static final DeferredRegister.Blocks BLOECKE = DeferredRegister.createBlocks(Brewmaster.MOD_ID);
    private static final DeferredRegister.Items GEGENSTAENDE = DeferredRegister.createItems(Brewmaster.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCKENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Brewmaster.MOD_ID);
    private static final DeferredRegister.DataComponents KOMPONENTEN = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Brewmaster.MOD_ID);
    private static final DeferredRegister<MobEffect> EFFEKTE = DeferredRegister.create(Registries.MOB_EFFECT, Brewmaster.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUES = DeferredRegister.create(Registries.MENU, Brewmaster.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ANHAENGE = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Brewmaster.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> REITER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Brewmaster.MOD_ID);

    // ------------------------------------------------------------------------------------------------ Komponenten

    public static final Supplier<DataComponentType<Ware>> WARE = komponente("ware", Ware.CODEC, Ware.STREAM_CODEC);
    public static final Supplier<DataComponentType<Hefeprobe>> HEFEPROBE = komponente("hefeprobe", Hefeprobe.CODEC, Hefeprobe.STREAM_CODEC);
    public static final Supplier<DataComponentType<Sud>> SUD = komponente("sud", Sud.CODEC, ByteBufCodecs.fromCodecWithRegistries(Sud.CODEC));
    public static final Supplier<DataComponentType<Integer>> PORTIONEN = komponente("portionen", Codec.INT, ByteBufCodecs.VAR_INT);
    public static final Supplier<DataComponentType<Gebraeu>> GEBRAEU = komponente("gebraeu", Gebraeu.CODEC, Gebraeu.STREAM_CODEC);
    public static final Supplier<DataComponentType<Rezept>> REZEPT = komponente("rezept", Rezept.CODEC, ByteBufCodecs.fromCodecWithRegistries(Rezept.CODEC));

    // ------------------------------------------------------------------------------------------------ Tags

    public static final TagKey<Block> WAERMEQUELLEN = TagKey.create(Registries.BLOCK, Brewmaster.id("waermequellen"));
    /** Brennstoff, der in der Darre Rauch gibt. */
    public static final TagKey<Item> RAUCHHOLZ = TagKey.create(Registries.ITEM, Brewmaster.id("rauchholz"));

    // ------------------------------------------------------------------------------------------------ Geraete

    public static final DeferredBlock<GeraetBlock> MALZTENNE = geraet(GeraetArt.MALZTENNE, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GeraetBlock> DARRE = geraet(GeraetArt.DARRE, MapColor.COLOR_RED, SoundType.STONE);
    public static final DeferredBlock<GeraetBlock> MAISCHBOTTICH = geraet(GeraetArt.MAISCHBOTTICH, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GeraetBlock> SUDKESSEL = geraet(GeraetArt.SUDKESSEL, MapColor.COLOR_ORANGE, SoundType.COPPER);
    public static final DeferredBlock<GeraetBlock> GAERBOTTICH = geraet(GeraetArt.GAERBOTTICH, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GeraetBlock> REIFEFASS = geraet(GeraetArt.REIFEFASS, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GeraetBlock> KELTER = geraet(GeraetArt.KELTER, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GeraetBlock> BRENNBLASE = geraet(GeraetArt.BRENNBLASE, MapColor.COLOR_ORANGE, SoundType.COPPER);
    public static final DeferredBlock<RuettelpultBlock> RUETTELPULT = mitItem("ruettelpult", RuettelpultBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2)
            .sound(SoundType.WOOD).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<FangglasBlock> FANGGLAS = mitItem("fangglas", FangglasBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS).noOcclusion().randomTicks().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BierBlock> BIERKRUG = BLOECKE.registerBlock("bier", p -> new BierBlock(p, BierBlock.Gefaess.KRUG),
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.3F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BierBlock> WEINFLASCHE = BLOECKE.registerBlock("flasche", p -> new BierBlock(p, BierBlock.Gefaess.WEINFLASCHE),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<BierBlock> SCHNAPSBLOCK = BLOECKE.registerBlock("schnaps", p -> new BierBlock(p, BierBlock.Gefaess.SCHNAPSFLASCHE),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.DESTROY));

    // ------------------------------------------------------------------------------------------------ Brauanlage

    public static final DeferredBlock<KesselblechBlock> KESSELBLECH = mitItem("kesselblech", KesselblechBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2).sound(SoundType.COPPER));
    public static final DeferredBlock<GrossGeraetBlock> GROSS_MAISCHBOTTICH = gross(GeraetArt.MAISCHBOTTICH, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GrossGeraetBlock> GROSS_SUDKESSEL = gross(GeraetArt.SUDKESSEL, MapColor.COLOR_ORANGE, SoundType.COPPER);
    public static final DeferredBlock<GrossGeraetBlock> GROSS_GAERBOTTICH = gross(GeraetArt.GAERBOTTICH, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GrossGeraetBlock> GROSS_REIFEFASS = gross(GeraetArt.REIFEFASS, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GrossGeraetBlock> GROSS_KELTER = gross(GeraetArt.KELTER, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<GrossGeraetBlock> GROSS_BRENNBLASE = gross(GeraetArt.BRENNBLASE, MapColor.COLOR_ORANGE, SoundType.COPPER);
    public static final DeferredBlock<RohrBlock> ROHR = mitItem("rohr", RohrBlock::new, technik(MapColor.COLOR_ORANGE, SoundType.COPPER));
    public static final DeferredBlock<VentilBlock> VENTIL = mitItem("ventil", VentilBlock::new, technik(MapColor.COLOR_ORANGE, SoundType.COPPER));
    public static final DeferredBlock<PumpeBlock> PUMPE = mitItem("pumpe", PumpeBlock::new, technik(MapColor.COLOR_ORANGE, SoundType.COPPER));
    public static final DeferredBlock<WelleBlock> WELLE = mitItem("welle", WelleBlock::new, technik(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<GetriebeBlock> GETRIEBE = mitItem("getriebe", GetriebeBlock::new, technik(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<WasserradBlock> WASSERRAD = mitItem("wasserrad", WasserradBlock::new, technik(MapColor.WOOD, SoundType.WOOD));
    public static final DeferredBlock<StirlingBlock> STIRLINGMOTOR = mitItem("stirlingmotor", StirlingBlock::new, technik(MapColor.METAL, SoundType.METAL));

    // ------------------------------------------------------------------------------------------------ Gegenstaende

    public static final DeferredItem<WareItem> GRUENMALZ = GEGENSTAENDE.registerItem("gruenmalz", WareItem::new);
    public static final DeferredItem<WareItem> MALZ = GEGENSTAENDE.registerItem("malz", WareItem::new);
    public static final DeferredItem<WareItem> ROESTGUT = GEGENSTAENDE.registerItem("roestgut", WareItem::new);
    public static final DeferredItem<HefeItem> HEFE = GEGENSTAENDE.registerItem("hefe", HefeItem::new);
    public static final DeferredItem<SudkanneItem> SUDKANNE = GEGENSTAENDE.registerItem("sudkanne", SudkanneItem::new);
    public static final DeferredItem<Item> KUEHLAUFSATZ = GEGENSTAENDE.registerSimpleItem("kuehlaufsatz", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> HEIZAUFSATZ = GEGENSTAENDE.registerSimpleItem("heizaufsatz", new Item.Properties().stacksTo(1));
    public static final DeferredItem<RezeptkarteItem> REZEPTKARTE = GEGENSTAENDE.registerItem("rezeptkarte", RezeptkarteItem::new);
    public static final DeferredItem<BraubuchItem> BRAUBUCH = GEGENSTAENDE.registerItem("braubuch", BraubuchItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BierItem> BIER = GEGENSTAENDE.registerItem("bier", p -> new BierItem(BIERKRUG.get(), p, GeraetBlock.KRUG), new Item.Properties().stacksTo(16));
    public static final DeferredItem<BierItem> FLASCHE = GEGENSTAENDE.registerItem("flasche", p -> new BierItem(WEINFLASCHE.get(), p, GeraetBlock.FLASCHE), new Item.Properties().stacksTo(16));
    public static final DeferredItem<BierItem> SCHNAPS = GEGENSTAENDE.registerItem("schnaps", p -> new BierItem(SCHNAPSBLOCK.get(), p, GeraetBlock.SCHNAPSFLASCHE), new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SCHNAPSFLASCHE = GEGENSTAENDE.registerSimpleItem("schnapsflasche");

    // ------------------------------------------------------------------------------------------------ Block-Entities

    public static final Supplier<BlockEntityType<BierBlockEntity>> BIER_BE = BLOCKENTITIES.register("bier", () -> BlockEntityType.Builder.of(BierBlockEntity::new, BIERKRUG.get(), WEINFLASCHE.get(), SCHNAPSBLOCK.get()).build(null));
    public static final Supplier<BlockEntityType<Malztenne>> MALZTENNE_BE = BLOCKENTITIES.register("malztenne", () -> BlockEntityType.Builder.of(Malztenne::new, MALZTENNE.get()).build(null));
    public static final Supplier<BlockEntityType<Darre>> DARRE_BE = BLOCKENTITIES.register("darre", () -> BlockEntityType.Builder.of(Darre::new, DARRE.get()).build(null));
    public static final Supplier<BlockEntityType<Maischbottich>> MAISCHBOTTICH_BE = BLOCKENTITIES.register("maischbottich",
            () -> BlockEntityType.Builder.of(Maischbottich::new, MAISCHBOTTICH.get(), GROSS_MAISCHBOTTICH.get()).build(null));
    public static final Supplier<BlockEntityType<Sudkessel>> SUDKESSEL_BE = BLOCKENTITIES.register("sudkessel",
            () -> BlockEntityType.Builder.of(Sudkessel::new, SUDKESSEL.get(), GROSS_SUDKESSEL.get()).build(null));
    public static final Supplier<BlockEntityType<Gaerbottich>> GAERBOTTICH_BE = BLOCKENTITIES.register("gaerbottich",
            () -> BlockEntityType.Builder.of(Gaerbottich::new, GAERBOTTICH.get(), GROSS_GAERBOTTICH.get()).build(null));
    public static final Supplier<BlockEntityType<Reifefass>> REIFEFASS_BE = BLOCKENTITIES.register("reifefass",
            () -> BlockEntityType.Builder.of(Reifefass::new, REIFEFASS.get(), GROSS_REIFEFASS.get()).build(null));
    public static final Supplier<BlockEntityType<Kelter>> KELTER_BE = BLOCKENTITIES.register("kelter",
            () -> BlockEntityType.Builder.of(Kelter::new, KELTER.get(), GROSS_KELTER.get()).build(null));
    public static final Supplier<BlockEntityType<Brennblase>> BRENNBLASE_BE = BLOCKENTITIES.register("brennblase",
            () -> BlockEntityType.Builder.of(Brennblase::new, BRENNBLASE.get(), GROSS_BRENNBLASE.get()).build(null));
    public static final Supplier<BlockEntityType<Ruettelpult>> RUETTELPULT_BE = BLOCKENTITIES.register("ruettelpult",
            () -> BlockEntityType.Builder.of(Ruettelpult::new, RUETTELPULT.get()).build(null));
    public static final Supplier<BlockEntityType<PumpeBlockEntity>> PUMPE_BE = BLOCKENTITIES.register("pumpe", () -> BlockEntityType.Builder.of(PumpeBlockEntity::new, PUMPE.get()).build(null));
    public static final Supplier<BlockEntityType<TriebBlockEntity>> TRIEB_BE = BLOCKENTITIES.register("trieb",
            () -> BlockEntityType.Builder.of(TriebBlockEntity::new, WELLE.get(), GETRIEBE.get(), WASSERRAD.get(), STIRLINGMOTOR.get()).build(null));

    // ------------------------------------------------------------------------------------------------ Uebriges

    public static final DeferredHolder<MobEffect, Nachwirkung.Sprunghaft> SPRUNGHAFT = EFFEKTE.register("sprunghaft", Nachwirkung.Sprunghaft::new);
    public static final DeferredHolder<MobEffect, Nachwirkung.Feuerzunge> FEUERZUNGE = EFFEKTE.register("feuerzunge", Nachwirkung.Feuerzunge::new);
    public static final DeferredHolder<MobEffect, Nachwirkung.Bienenfreund> BIENENFREUND = EFFEKTE.register("bienenfreund", Nachwirkung.Bienenfreund::new);
    public static final DeferredHolder<MobEffect, Nachwirkung.Magenputzer> MAGENPUTZER = EFFEKTE.register("magenputzer", Nachwirkung.Magenputzer::new);
    public static final Supplier<MenuType<GeraetMenu>> GERAET_MENU = MENUES.register("geraet", () -> IMenuTypeExtension.create(GeraetMenu::new));
    public static final Supplier<AttachmentType<Wissen>> WISSEN = ANHAENGE.register("wissen", () -> AttachmentType.builder(() -> Wissen.LEER).serialize(Wissen.CODEC).copyOnDeath().build());
    /** Was das zuletzt getrunkene Gebraeu bewirkt hat, damit das naechste es abloesen kann. */
    public static final Supplier<AttachmentType<List<Trunk.Rest>>> GETRUNKEN = ANHAENGE.register("getrunken",
            () -> AttachmentType.<List<Trunk.Rest>>builder(() -> List.of()).serialize(Trunk.Rest.CODEC.listOf()).build());

    private Inhalt()
    {
    }

    private static <T> Supplier<DataComponentType<T>> komponente(final String name, final Codec<T> codec, final StreamCodec<? super RegistryFriendlyByteBuf, T> netz)
    {
        return KOMPONENTEN.registerComponentType(name, b -> b.persistent(codec).networkSynchronized(netz).cacheEncoding());
    }

    private static DeferredBlock<GeraetBlock> geraet(final GeraetArt art, final MapColor farbe, final SoundType klang)
    {
        return mitItem(art.getSerializedName(), p -> new GeraetBlock(p, art), BlockBehaviour.Properties.of().mapColor(farbe).strength(2).sound(klang).noOcclusion()
                .forceSolidOn().pushReaction(PushReaction.BLOCK));
    }

    /** forceSolidOn: Sonst spuelt fliessendes Wasser schmale Bloecke weg, und ein Wasserrad steht nun einmal darin. */
    private static BlockBehaviour.Properties technik(final MapColor farbe, final SoundType klang)
    {
        return BlockBehaviour.Properties.of().mapColor(farbe).strength(1.5F).sound(klang).noOcclusion().forceSolidOn();
    }

    /** Grossgeraete haben keinen eigenen Gegenstand, sie entstehen aus Kesselblech. */
    private static DeferredBlock<GrossGeraetBlock> gross(final GeraetArt art, final MapColor farbe, final SoundType klang)
    {
        return BLOECKE.registerBlock("gross_" + art.getSerializedName(), p -> new GrossGeraetBlock(p, art),
                BlockBehaviour.Properties.of().mapColor(farbe).strength(2).sound(klang).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK));
    }

    private static <B extends Block> DeferredBlock<B> mitItem(final String name, final java.util.function.Function<BlockBehaviour.Properties, B> bau, final BlockBehaviour.Properties p)
    {
        final DeferredBlock<B> b = BLOECKE.registerBlock(name, bau, p);
        GEGENSTAENDE.registerSimpleBlockItem(b);
        return b;
    }

    public static void register(final IEventBus bus)
    {
        // Bis 0.4 gehoerten Zuchtrahmen und Wildpflanzen dem Braumeister: Was davon in der Welt oder in Kisten steht, bleibt erhalten
        Stream.concat(Stream.of("zuchtrahmen"), fantasyserver.botanik.inhalt.Inhalt.WILD.stream().map(w -> "wild_" + w)).forEach(n -> {
            BLOECKE.addAlias(Brewmaster.id(n), Botanik.id(n));
            GEGENSTAENDE.addAlias(Brewmaster.id(n), Botanik.id(n));
        });
        REITER.register("braumeister", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.brewmaster")).icon(() -> new ItemStack(SUDKESSEL.get()))
                .displayItems(Inhalt::zeige).build());
        List.of(BLOECKE, GEGENSTAENDE, BLOCKENTITIES, KOMPONENTEN, EFFEKTE, MENUES, ANHAENGE, REITER).forEach(r -> r.register(bus));
        bus.addListener(Inhalt::anschluesse);
    }

    private static void anschluesse(final RegisterCapabilitiesEvent e)
    {
        for (final Supplier<? extends BlockEntityType<? extends GeraetBlockEntity>> t : List.<Supplier<? extends BlockEntityType<? extends GeraetBlockEntity>>>of(MALZTENNE_BE, DARRE_BE,
                MAISCHBOTTICH_BE, SUDKESSEL_BE, GAERBOTTICH_BE, REIFEFASS_BE, KELTER_BE, RUETTELPULT_BE, BRENNBLASE_BE))
        {
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, t.get(), (g, seite) -> g.anschluss());
        }
        // Trichter duerfen an jeden Block eines Grossgeraets
        e.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, be, seite) -> {
            final GeraetBlockEntity g = state.getBlock() instanceof GrossGeraetBlock b ? b.geraet(level, pos, state) : null;
            return g == null ? null : g.anschluss();
        }, GROSS_MAISCHBOTTICH.get(), GROSS_SUDKESSEL.get(), GROSS_GAERBOTTICH.get(), GROSS_REIFEFASS.get(), GROSS_KELTER.get(), GROSS_BRENNBLASE.get());
    }

    private static void zeige(final CreativeModeTab.ItemDisplayParameters p, final CreativeModeTab.Output aus)
    {
        for (final DeferredHolder<Item, ? extends Item> i : GEGENSTAENDE.getEntries())
        {
            if (i.get() instanceof BlockItem && !(i.get() instanceof BierItem))
            {
                aus.accept(i.get());
            }
        }
        List.of(SUDKANNE, SCHNAPSFLASCHE, KUEHLAUFSATZ, HEIZAUFSATZ, REZEPTKARTE, BRAUBUCH).forEach(i -> aus.accept(i.get()));
        Register.alle(p.holders(), Register.HEFE).forEach((id, h) -> {
            if (!id.equals(Hefen.BACKHEFE))
            {
                aus.accept(Hefen.stack(new Hefeprobe(id, 1), 1));
            }
        });
    }
}
