package fantasyserver.brewmaster.geraet;

import com.mojang.serialization.MapCodec;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Block aller Geraete. Rechtsklick mit Sudkanne, Wassereimer, Krug oder Rezeptkarte wirkt direkt, sonst oeffnet sich das Menue. */
public class GeraetBlock extends BaseEntityBlock
{
    public static final DirectionProperty RICHTUNG = HorizontalDirectionalBlock.FACING;
    /** Ein Vorgang laeuft oder das Fass ist gefuellt. */
    public static final BooleanProperty AN = BooleanProperty.create("an");
    public static final ResourceLocation KRUG = ResourceLocation.fromNamespaceAndPath("brewery", "beer_mug");
    public static final ResourceLocation FLASCHE = ResourceLocation.fromNamespaceAndPath("vinery", "wine_bottle");
    public static final ResourceLocation SCHNAPSFLASCHE = fantasyserver.brewmaster.Brewmaster.id("schnapsflasche");
    private static final VoxelShape FLACH = box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape BOTTICH = box(1, 0, 1, 15, 15, 15);

    protected final GeraetArt art;

    public GeraetBlock(final Properties p, final GeraetArt art)
    {
        super(p);
        this.art = art;
        registerDefaultState(defaultBlockState().setValue(RICHTUNG, Direction.NORTH).setValue(AN, false));
    }

    public GeraetArt art()
    {
        return art;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(p -> new GeraetBlock(p, art));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        b.add(RICHTUNG, AN);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(RICHTUNG, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(final BlockState s, final Rotation r)
    {
        return s.setValue(RICHTUNG, r.rotate(s.getValue(RICHTUNG)));
    }

    @Override
    protected BlockState mirror(final BlockState s, final Mirror m)
    {
        return s.rotate(m.getRotation(s.getValue(RICHTUNG)));
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return art == GeraetArt.MALZTENNE ? FLACH : art == GeraetArt.DARRE ? net.minecraft.world.phys.shapes.Shapes.block() : BOTTICH;
    }

    /** Das Geraet zu diesem Block. Beim Grossgeraet gehoeren alle 27 Bloecke zu einem. */
    @javax.annotation.Nullable
    public GeraetBlockEntity geraet(final BlockGetter level, final BlockPos pos, final BlockState state)
    {
        return level.getBlockEntity(pos) instanceof GeraetBlockEntity g ? g : null;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return switch (art)
        {
            case MALZTENNE -> new Malztenne(pos, state);
            case DARRE -> new Darre(pos, state);
            case MAISCHBOTTICH -> new Maischbottich(pos, state);
            case SUDKESSEL -> new Sudkessel(pos, state);
            case GAERBOTTICH -> new Gaerbottich(pos, state);
            case REIFEFASS -> new Reifefass(pos, state);
            case KELTER -> new Kelter(pos, state);
            case RUETTELPULT -> new Ruettelpult(pos, state);
            case BRENNBLASE -> new Brennblase(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> typ)
    {
        return level.isClientSide() || art == GeraetArt.REIFEFASS ? null : (l, p, s, be) -> {
            if (be instanceof GeraetBlockEntity g)
            {
                GeraetBlockEntity.tick(l, p, s, g);
            }
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
                                              final BlockHitResult treffer)
    {
        final GeraetBlockEntity g = geraet(level, pos, state);
        if (g == null)
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide())
        {
            return wirktDirekt(stack, g) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (SudkanneItem.voll(stack))
        {
            final Sud s = stack.get(Inhalt.SUD.get());
            final int zahl = Math.min(SudkanneItem.portionen(stack), g.frei(s));
            if (zahl > 0)
            {
                SudkanneItem.vereinzle(stack, player);
                g.fuelle(s, zahl, player.getGameProfile().getName());
                SudkanneItem.nimm(stack, zahl);
                klang(level, pos, SoundEvents.BUCKET_EMPTY);
            }
            else
            {
                melde(player, g.laeuft() ? "laeuft" : g.sud() != null ? "voll" : "falsche_phase");
            }
            return ItemInteractionResult.CONSUME;
        }
        if (SudkanneItem.leer(stack) && g.sud() != null)
        {
            if (!g.sudFertig())
            {
                melde(player, "laeuft");
                return ItemInteractionResult.CONSUME;
            }
            // Zurueck in der Kanne waeren Reifezeit, Holz und Zugaben verloren
            if (g instanceof Reifefass f && f.reift() && !player.isSecondaryUseActive())
            {
                melde(player, "fass_reift");
                return ItemInteractionResult.CONSUME;
            }
            // Eine einzelne leere Kanne wird gefuellt, aus einem Stapel kommt eine heraus. Sie fasst einen einfachen Sud
            final ItemStack kanne = stack.copyWithCount(1);
            final int zahl = Math.min(Sud.KRUEGE, g.portionen());
            SudkanneItem.fuelle(kanne, g.sud(), zahl);
            stack.shrink(1);
            gib(player, hand, stack, kanne);
            g.entnimm(zahl);
            klang(level, pos, SoundEvents.BUCKET_FILL);
            return ItemInteractionResult.CONSUME;
        }
        if (stack.is(Items.WATER_BUCKET) && art.brauchtWasser())
        {
            if (g.fuelleWasser())
            {
                if (!player.hasInfiniteMaterials())
                {
                    player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                }
                klang(level, pos, SoundEvents.BUCKET_EMPTY);
            }
            return ItemInteractionResult.CONSUME;
        }
        final Saft saft = g instanceof Gaerbottich ? Saft.von(stack).orElse(null) : null;
        if (saft != null)
        {
            final Sud s = saft.most(g.zutaten());
            final int zahl = Math.min(player.isSecondaryUseActive() ? stack.getCount() : 1, g.frei(s));
            if (zahl > 0)
            {
                final ItemStack leer = stack.getCraftingRemainingItem();
                g.fuelle(s, zahl, player.getGameProfile().getName());
                stack.consume(zahl, player);
                if (!leer.isEmpty() && !player.hasInfiniteMaterials())
                {
                    gib(player, hand, stack, leer.copyWithCount(zahl));
                }
                klang(level, pos, SoundEvents.BOTTLE_EMPTY);
            }
            else
            {
                melde(player, g.laeuft() ? "laeuft" : "voll");
            }
            return ItemInteractionResult.CONSUME;
        }
        if (g instanceof Reifefass f && f.sud() != null && istGefaess(stack))
        {
            final Getraenkeart was = f.sud().art();
            if (!ist(stack, was == Getraenkeart.SCHNAPS ? SCHNAPSFLASCHE : was.flasche() ? FLASCHE : KRUG))
            {
                melde(player, was == Getraenkeart.SCHNAPS ? "schnapsflasche" : was.flasche() ? "flasche" : "krug");
                return ItemInteractionResult.CONSUME;
            }
            // Geduckt fuellt der Hahn alle Kruege oder Flaschen in der Hand
            final int zahl = Math.min(player.isSecondaryUseActive() ? stack.getCount() : 1, f.portionen());
            final ItemStack bier = f.zapfe(zahl);
            if (!bier.isEmpty())
            {
                bier.get(Inhalt.GEBRAEU.get()).stil().ifPresent(s -> Wissen.lerneStil(player, s));
                stack.consume(zahl, player);
                gib(player, hand, stack, bier);
                klang(level, pos, SoundEvents.BOTTLE_FILL);
            }
            return ItemInteractionResult.CONSUME;
        }
        if (stack.is(Inhalt.REZEPTKARTE.get()))
        {
            karte(stack, g, player);
            return ItemInteractionResult.CONSUME;
        }
        if (g instanceof Sudkessel k && k.laeuft() && k.istGabe(stack))
        {
            final int zahl = player.isSecondaryUseActive() ? stack.getCount() : 1;
            if (k.wirfHinein(stack, zahl))
            {
                player.displayClientMessage(Component.translatable("meldung.brewmaster.gabe", zahl, stack.getHoverName(), Math.round(k.temperatur())), true);
                stack.consume(zahl, player);
                klang(level, pos, SoundEvents.GENERIC_SPLASH);
            }
            else
            {
                melde(player, "gaben_voll");
            }
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static boolean ist(final ItemStack s, final ResourceLocation id)
    {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).equals(id);
    }

    /** Leerer Bierkrug, leere Wein- oder Schnapsflasche. */
    private static boolean istGefaess(final ItemStack s)
    {
        return ist(s, KRUG) || ist(s, FLASCHE) || ist(s, SCHNAPSFLASCHE);
    }

    /** Dieser Gegenstand tut am Geraet etwas, statt das Menue zu oeffnen. */
    public boolean wirktDirekt(final ItemStack s, final GeraetBlockEntity g)
    {
        return s.is(Inhalt.SUDKANNE.get()) && (SudkanneItem.voll(s) || g.sud() != null) || s.is(Items.WATER_BUCKET) && art.brauchtWasser() || s.is(Inhalt.REZEPTKARTE.get())
                || g instanceof Reifefass && g.sud() != null && istGefaess(s) || g instanceof Gaerbottich && Saft.von(s).isPresent() || g instanceof Sudkessel && g.laeuft() && g.istGabe(s);
    }

    /** Leere Karte: das Rezept aus dem Fass aufschreiben. Beschriebene Karte: die Einstellungen uebernehmen. */
    private static void karte(final ItemStack stack, final GeraetBlockEntity g, final Player player)
    {
        final Rezept r = stack.get(Inhalt.REZEPT.get());
        if (r != null)
        {
            if (g.laeuft())
            {
                melde(player, "laeuft");
                return;
            }
            player.displayClientMessage(Component.translatable("meldung.brewmaster.rezept." + (g.uebernimm(r) ? "uebernommen" : "nichts")), true);
        }
        else if (g instanceof Reifefass f && f.sud() != null)
        {
            final ItemStack neu = stack.copyWithCount(1);
            neu.set(Inhalt.REZEPT.get(), f.rezept());
            stack.consume(1, player);
            player.getInventory().placeItemBackInInventory(neu);
            Wissen.merkeRezept(player, f.rezept());
            player.displayClientMessage(Component.translatable("meldung.brewmaster.rezept.geschrieben"), true);
        }
        else
        {
            melde(player, "karte_leer");
        }
    }

    static void gib(final Player player, final InteractionHand hand, final ItemStack rest, final ItemStack neu)
    {
        if (rest.isEmpty())
        {
            player.setItemInHand(hand, neu);
        }
        else
        {
            player.getInventory().placeItemBackInInventory(neu);
        }
    }

    static void melde(final Player player, final String grund)
    {
        player.displayClientMessage(Component.translatable("hindernis.brewmaster." + grund), true);
    }

    static void klang(final Level level, final BlockPos pos, final SoundEvent s)
    {
        level.playSound(null, pos, s, SoundSource.BLOCKS, 0.8F, 1);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        final GeraetBlockEntity g = geraet(level, pos, state);
        if (player instanceof ServerPlayer s && g != null)
        {
            s.openMenu(g, g.getBlockPos());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Ein gefuellt aufgestelltes Geraet zeigt gleich, dass etwas darin ist. */
    @Override
    public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, @javax.annotation.Nullable final net.minecraft.world.entity.LivingEntity wer, final ItemStack stack)
    {
        super.setPlacedBy(level, pos, state, wer, stack);
        if (level.getBlockEntity(pos) instanceof GeraetBlockEntity g)
        {
            g.frischeAuf();
        }
    }

    /** Laeuft etwas oder ist ein Sud darin, faellt das Geraet samt Inhalt. Sonst Geraet und Gegenstaende einzeln. */
    @Override
    protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder b)
    {
        final ItemStack geraet = new ItemStack(this);
        final List<ItemStack> l = new ArrayList<>(List.of(geraet));
        if (b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof GeraetBlockEntity g)
        {
            if (g.gefuellt())
            {
                g.saveToItem(geraet, b.getLevel().registryAccess());
            }
            else
            {
                l.addAll(g.inhalt());
            }
        }
        return l;
    }

    @Override
    public void appendHoverText(final ItemStack stack, final net.minecraft.world.item.Item.TooltipContext ctx, final List<Component> zeilen, final net.minecraft.world.item.TooltipFlag flag)
    {
        zeilen.add(Component.translatable("tooltip.brewmaster.geraet." + art.getSerializedName()).withStyle(net.minecraft.ChatFormatting.GRAY));
        if (stack.has(DataComponents.BLOCK_ENTITY_DATA))
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.gefuellt").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(final BlockState state)
    {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos)
    {
        final GeraetBlockEntity g = geraet(level, pos, state);
        return g == null ? 0 : g.signal();
    }

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (!state.getValue(AN) || art == GeraetArt.REIFEFASS || art == GeraetArt.MALZTENNE || art == GeraetArt.KELTER || art == GeraetArt.RUETTELPULT)
        {
            return;
        }
        final double x = pos.getX() + 0.25 + zufall.nextDouble() * 0.5;
        final double z = pos.getZ() + 0.25 + zufall.nextDouble() * 0.5;
        if (art == GeraetArt.GAERBOTTICH)
        {
            if (zufall.nextInt(3) == 0)
            {
                level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 1.02, z, 0, 0.01, 0);
            }
            return;
        }
        level.addParticle(art == GeraetArt.DARRE ? ParticleTypes.SMOKE : ParticleTypes.CLOUD, x, pos.getY() + 1.05, z, 0, 0.03, 0);
        if (zufall.nextInt(12) == 0)
        {
            level.playLocalSound(pos, art == GeraetArt.DARRE ? SoundEvents.CAMPFIRE_CRACKLE : SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.4F, 1, false);
        }
    }
}
