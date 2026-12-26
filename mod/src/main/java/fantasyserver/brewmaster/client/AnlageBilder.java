package fantasyserver.brewmaster.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.anlage.PumpeBlock;
import fantasyserver.brewmaster.anlage.PumpeBlockEntity;
import fantasyserver.brewmaster.antrieb.GetriebeBlock;
import fantasyserver.brewmaster.antrieb.StirlingBlock;
import fantasyserver.brewmaster.antrieb.TriebBlockEntity;
import fantasyserver.brewmaster.antrieb.Triebwerk;
import fantasyserver.brewmaster.antrieb.WasserradBlock;
import fantasyserver.brewmaster.antrieb.WelleBlock;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/** Zeichnet, was sich in der Brauanlage bewegt: Fluessigkeit, Ruehrwerke, Raeder, Wellen und Pumpen. */
final class AnlageBilder
{
    private static final int WASSER = 0x3F76E4;
    private static final int WEITE = 96;
    private static final float PIXEL = 1 / 16F;

    private static final ModelResourceLocation SPIEGEL_MAISCHE = teil("spiegel_maischbottich");
    private static final ModelResourceLocation SPIEGEL_SUD = teil("spiegel_sudkessel");
    private static final ModelResourceLocation SAEULE = teil("saeule");
    private static final ModelResourceLocation RUEHRWERK_MAISCHE = teil("ruehrwerk_maischbottich");
    private static final ModelResourceLocation RUEHRWERK_SUD = teil("ruehrwerk_sudkessel");
    private static final ModelResourceLocation GLOCKE = teil("glocke");
    private static final ModelResourceLocation PRESSE = teil("presse");
    private static final ModelResourceLocation SPIEGEL_KELTER = teil("spiegel_kelter");
    private static final ModelResourceLocation ZEIGER = teil("zeiger");
    private static final ModelResourceLocation WELLE = teil("welle");
    private static final ModelResourceLocation RAD = teil("rad");
    private static final ModelResourceLocation SCHWUNGRAD = teil("schwungrad");
    private static final ModelResourceLocation KOLBEN = teil("kolben");
    private static final ModelResourceLocation LAUFRAD = teil("laufrad");
    private static final ModelResourceLocation ZAHNRAD = teil("zahnrad");
    private static final ModelResourceLocation WELLENSTUMPF = teil("wellenstumpf");
    private static final ModelResourceLocation LAGER = teil("lager");
    private static final ModelResourceLocation LAGERPLATTE = teil("lagerplatte");
    private static final List<ModelResourceLocation> ALLE = List.of(SPIEGEL_MAISCHE, SPIEGEL_SUD, SAEULE, RUEHRWERK_MAISCHE, RUEHRWERK_SUD, GLOCKE, PRESSE, SPIEGEL_KELTER, ZEIGER, WELLE, RAD, SCHWUNGRAD, KOLBEN, LAUFRAD,
            ZAHNRAD, WELLENSTUMPF, LAGER, LAGERPLATTE);

    private AnlageBilder()
    {
    }

    private static ModelResourceLocation teil(final String name)
    {
        return ModelResourceLocation.standalone(Brewmaster.id("block/teil/" + name));
    }

    static void modelle(final ModelEvent.RegisterAdditional e)
    {
        ALLE.forEach(e::register);
    }

    static void zeichner(final EntityRenderersEvent.RegisterRenderers e)
    {
        e.registerBlockEntityRenderer(Inhalt.MAISCHBOTTICH_BE.get(), c -> new Gross<>());
        e.registerBlockEntityRenderer(Inhalt.SUDKESSEL_BE.get(), c -> new Gross<>());
        e.registerBlockEntityRenderer(Inhalt.GAERBOTTICH_BE.get(), c -> new Gross<>());
        e.registerBlockEntityRenderer(Inhalt.REIFEFASS_BE.get(), c -> new Gross<>());
        e.registerBlockEntityRenderer(Inhalt.KELTER_BE.get(), c -> new Gross<>());
        e.registerBlockEntityRenderer(Inhalt.BRENNBLASE_BE.get(), c -> new Gross<>());
        e.registerBlockEntityRenderer(Inhalt.TRIEB_BE.get(), c -> new Trieb());
        e.registerBlockEntityRenderer(Inhalt.PUMPE_BE.get(), c -> new Pumpe());
    }

    private static void male(final ModelResourceLocation welches, final BlockState state, final PoseStack pose, final MultiBufferSource puffer, final int farbe, final int licht)
    {
        final Minecraft mc = Minecraft.getInstance();
        final BakedModel m = mc.getModelManager().getModel(welches);
        final VertexConsumer v = puffer.getBuffer(Sheets.cutoutBlockSheet());
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), v, state, m, (farbe >> 16 & 255) / 255F, (farbe >> 8 & 255) / 255F, (farbe & 255) / 255F, licht,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
    }

    /** Dreht um die Blockmitte so, wie es die Blockstates tun: Das Modell schaut nach Norden. */
    private static void richte(final PoseStack pose, final Direction d)
    {
        pose.translate(0.5F, 0.5F, 0.5F);
        if (d.getAxis().isVertical())
        {
            pose.mulPose(Axis.XP.rotationDegrees(d == Direction.UP ? 90 : -90));
        }
        else
        {
            pose.mulPose(Axis.YP.rotationDegrees(180 - d.toYRot()));
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    private static void umMitte(final PoseStack pose, final Axis achse, final float grad)
    {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(achse.rotationDegrees(grad));
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    private static float zeit(final BlockEntity be, final float teil)
    {
        return be.getLevel().getGameTime() % 72000 + teil;
    }

    // ---------------------------------------------------------------------------------------------------- Grossgeraete

    /** Fluessigkeitsstand und Ruehrwerk. Einfache Geraete brauchen nichts davon. */
    private static final class Gross<T extends GeraetBlockEntity> implements BlockEntityRenderer<T>
    {
        @Override
        public void render(final T g, final float teil, final PoseStack pose, final MultiBufferSource puffer, final int unterlicht, final int overlay)
        {
            if (!g.gross() || g.getLevel() == null)
            {
                return;
            }
            final BlockState s = g.getBlockState();
            final Direction front = s.getValue(GeraetBlock.RICHTUNG);
            final float zeit = zeit(g, teil);
            final float stand = g.gleite(g.sud() != null ? g.portionen() / (float) g.fassung() : 0.1F * g.wasser(), zeit);
            final int farbe = g.sud() != null ? g.sud().rgb() : WASSER;
            final int licht = LevelRenderer.getLightColor(g.getLevel(), g.getBlockPos().relative(front, 2).above());
            pose.pushPose();
            richte(pose, front);
            switch (g.art())
            {
                case MAISCHBOTTICH ->
                {
                    spiegel(SPIEGEL_MAISCHE, s, pose, puffer, farbe, licht, 3.2F, 30, stand, 0);
                    ruehrwerk(RUEHRWERK_MAISCHE, s, pose, puffer, licht, g.laeuft() ? zeit * 3 : 0);
                }
                case SUDKESSEL ->
                {
                    // Kochende Wuerze wallt ein wenig
                    spiegel(SPIEGEL_SUD, s, pose, puffer, farbe, licht, 6.2F, 25, stand, g.laeuft() ? Mth.sin(zeit * 0.35F) * 0.35F : 0);
                    ruehrwerk(RUEHRWERK_SUD, s, pose, puffer, licht, g.laeuft() ? zeit * 4 : 0);
                }
                case GAERBOTTICH ->
                {
                    saeule(s, pose, puffer, farbe, licht, 0, 1, 17, 18 * stand, -14.5F);
                    // Die Glocke hebt sich mit jeder Blase
                    final float takt = zeit % 30 / 10;
                    pose.translate(0, (45 + (g.laeuft() && takt < 1 ? Mth.sin(takt * Mth.PI) * 1.6F : 0)) * PIXEL, 0);
                    male(GLOCKE, s, pose, puffer, 0xFFFFFF, licht);
                }
                case REIFEFASS -> saeule(s, pose, puffer, farbe, licht, 10.5F, 0.65F, 16, 20 * stand, -14.2F);
                case BRENNBLASE ->
                {
                    saeule(s, pose, puffer, farbe, licht, -7, 0.65F, 13, 12 * stand, -7.8F);
                    // Das Thermometer steigt beim Brennen und zittert dabei ein wenig
                    final float grad = g.laeuft() ? 50 - 90 * Math.min(1, g.fortschritt() * 4) + Mth.sin(zeit * 0.5F) * 3 : 50;
                    pose.translate(15 * PIXEL, 10 * PIXEL, -2.2F * PIXEL);
                    umMitte(pose, Axis.ZP, grad);
                    male(ZEIGER, s, pose, puffer, 0xFFFFFF, licht);
                }
                case KELTER ->
                {
                    // Der Most sammelt sich in der Wanne, die Spindel dreht den Deckel waehrend des Vorgangs herunter
                    spiegel(SPIEGEL_KELTER, s, pose, puffer, farbe, licht, 3.2F, 8, stand * (g.laeuft() ? g.fortschritt() : 1), 0);
                    pose.translate(0, -12 * (g.laeuft() ? g.fortschritt() : g.sud() != null ? 1 : 0) * PIXEL, 0);
                    ruehrwerk(PRESSE, s, pose, puffer, licht, g.laeuft() ? zeit * 1.5F : 0);
                }
                default ->
                {
                }
            }
            pose.popPose();
        }

        private static void spiegel(final ModelResourceLocation m, final BlockState s, final PoseStack pose, final MultiBufferSource puffer, final int farbe, final int licht, final float unten,
                                    final float oben, final float stand, final float wallen)
        {
            if (stand > 0.005F)
            {
                pose.pushPose();
                pose.translate(0, (unten + (oben - unten) * stand + wallen) * PIXEL, 0);
                male(m, s, pose, puffer, farbe, licht);
                pose.popPose();
            }
        }

        private static void ruehrwerk(final ModelResourceLocation m, final BlockState s, final PoseStack pose, final MultiBufferSource puffer, final int licht, final float grad)
        {
            pose.pushPose();
            umMitte(pose, Axis.YP, grad % 360);
            male(m, s, pose, puffer, 0xFFFFFF, licht);
            pose.popPose();
        }

        private static void saeule(final BlockState s, final PoseStack pose, final MultiBufferSource puffer, final int farbe, final int licht, final float quer, final float breit, final float unten,
                                   final float hoch, final float tief)
        {
            if (hoch > 0.1F)
            {
                pose.pushPose();
                pose.translate(0.5F + quer * PIXEL, unten * PIXEL, tief * PIXEL);
                pose.scale(breit, hoch * PIXEL, 1);
                pose.translate(-0.5F, 0, 0);
                male(SAEULE, s, pose, puffer, farbe, licht);
                pose.popPose();
            }
        }

        @Override
        public int getViewDistance()
        {
            return WEITE;
        }

        @Override
        public AABB getRenderBoundingBox(final T g)
        {
            final BlockPos p = g.getBlockPos();
            return g.gross() ? new AABB(p.getX() - 1, p.getY(), p.getZ() - 1, p.getX() + 2, p.getY() + 3.2, p.getZ() + 2) : new AABB(p);
        }
    }

    // ---------------------------------------------------------------------------------------------------- Antrieb

    private static boolean welleAn(final BlockEntity be, final Direction d)
    {
        final BlockState n = be.getLevel().getBlockState(be.getBlockPos().relative(d));
        return n.getBlock() instanceof Triebwerk.Teil t && t.greift(n, d.getOpposite());
    }

    /** Dreht ein nach Norden gebautes Teil auf der Seite d so wie die Welle, die dort ansetzt. */
    private static void mitWelle(final PoseStack pose, final Direction d, final float w)
    {
        umMitte(pose, Axis.ZP, d.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? w : -w);
    }

    /** Auf jeder Seite ein Kegelrad. Wo eine Welle ansetzt, kommen Lager und Wellenstumpf dazu. */
    private static void getriebe(final BlockEntity be, final BlockState s, final float w, final PoseStack pose, final MultiBufferSource puffer, final int licht)
    {
        for (final Direction d : Direction.values())
        {
            pose.pushPose();
            richte(pose, d);
            final boolean welle = welleAn(be, d);
            if (welle)
            {
                male(LAGER, s, pose, puffer, 0xFFFFFF, licht);
            }
            mitWelle(pose, d, w);
            if (welle)
            {
                male(WELLENSTUMPF, s, pose, puffer, 0xFFFFFF, licht);
            }
            // Je Achse etwas versetzt: So stecken die Zaehne benachbarter Raeder nicht ineinander
            umMitte(pose, Axis.ZP, d.getAxis().ordinal() * 15);
            male(ZAHNRAD, s, pose, puffer, 0xFFFFFF, licht);
            pose.popPose();
        }
    }

    private static final class Trieb implements BlockEntityRenderer<TriebBlockEntity>
    {
        @Override
        public void render(final TriebBlockEntity t, final float teil, final PoseStack pose, final MultiBufferSource puffer, final int licht, final int overlay)
        {
            final BlockState s = t.getBlockState();
            final float w = Triebwerk.winkel(s, t.getLevel().getGameTime(), teil);
            if (s.getBlock() instanceof GetriebeBlock)
            {
                getriebe(t, s, w, pose, puffer, licht);
                return;
            }
            pose.pushPose();
            if (s.getBlock() instanceof StirlingBlock)
            {
                final Direction d = s.getValue(StirlingBlock.RICHTUNG);
                richte(pose, d);
                for (int i = 0; i < 2; i++)
                {
                    pose.pushPose();
                    pose.translate((i == 0 ? -4 : 4) * PIXEL, (7 + 2 * Mth.sin((w + i * 90) * Mth.DEG_TO_RAD)) * PIXEL, -2 * PIXEL);
                    male(KOLBEN, s, pose, puffer, 0xFFFFFF, licht);
                    pose.popPose();
                }
                // Gleiche Drehrichtung wie die angeschlossene Welle
                umMitte(pose, Axis.ZP, d == Direction.NORTH || d == Direction.WEST ? w : -w);
                male(SCHWUNGRAD, s, pose, puffer, 0xFFFFFF, licht);
            }
            else
            {
                final boolean rad = s.getBlock() instanceof WasserradBlock;
                switch (s.getValue(rad ? WasserradBlock.ACHSE : WelleBlock.ACHSE))
                {
                    case Y -> umMitte(pose, Axis.ZP, 90);
                    case Z -> umMitte(pose, Axis.YP, -90);
                    default ->
                    {
                    }
                }
                umMitte(pose, Axis.XP, w);
                male(rad ? RAD : WELLE, s, pose, puffer, 0xFFFFFF, licht);
            }
            pose.popPose();
        }

        @Override
        public int getViewDistance()
        {
            return WEITE;
        }

        @Override
        public AABB getRenderBoundingBox(final TriebBlockEntity t)
        {
            return t.getBlockState().getBlock() instanceof WasserradBlock ? new AABB(t.getBlockPos()).inflate(1) : new AABB(t.getBlockPos());
        }
    }

    private static final class Pumpe implements BlockEntityRenderer<PumpeBlockEntity>
    {
        @Override
        public void render(final PumpeBlockEntity p, final float teil, final PoseStack pose, final MultiBufferSource puffer, final int licht, final int overlay)
        {
            final BlockState s = p.getBlockState();
            final Direction vor = s.getValue(PumpeBlock.RICHTUNG);
            final float w = Triebwerk.winkel(s, p.getLevel().getGameTime(), teil);
            pose.pushPose();
            richte(pose, vor);
            // Das Laufrad dreht nur, wenn die Pumpe wirklich foerdert
            umMitte(pose, Axis.ZP, s.getValue(PumpeBlock.AN) ? Math.abs(w) * 3 % 360 : 0);
            male(LAUFRAD, s, pose, puffer, 0xFFFFFF, licht);
            pose.popPose();
            for (final Direction d : Direction.values())
            {
                if (d.getAxis() != vor.getAxis() && welleAn(p, d))
                {
                    pose.pushPose();
                    richte(pose, d);
                    male(LAGERPLATTE, s, pose, puffer, 0xFFFFFF, licht);
                    mitWelle(pose, d, w);
                    male(WELLENSTUMPF, s, pose, puffer, 0xFFFFFF, licht);
                    pose.popPose();
                }
            }
        }
    }
}
