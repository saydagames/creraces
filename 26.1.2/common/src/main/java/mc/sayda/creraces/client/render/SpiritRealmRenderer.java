package mc.sayda.creraces.client.render;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.SpiritMobilityHandler;
import mc.sayda.creraces.registry.ModGameRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;

public class SpiritRealmRenderer {

    public static volatile boolean CLIENT_SPIRIT_FLAME_VISIBLE = true;

    public static void renderScreenTint(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;

        DataUtils.getVariables(mc.player).ifPresent(vars -> {
            if (vars.isInSpiritRealm()) {
                int width = mc.getWindow().getGuiScaledWidth();
                int height = mc.getWindow().getGuiScaledHeight();
                graphics.fill(0, 0, width, height, 0x2240BFFF);
            }
        });
    }

    public static void spawnSpiritFlameParticles(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) return;
        MinecraftServer localServer = minecraft.getSingleplayerServer();
        boolean flameVisible = localServer != null
                ? localServer.overworld().getGameRules().get(ModGameRules.SPIRIT_FLAME_VISIBLE.get())
                : CLIENT_SPIRIT_FLAME_VISIBLE;
        if (!flameVisible) return;
        if (SpiritMobilityHandler.isOnSpiritPlane(minecraft.player)) return;

        for (Player p : minecraft.level.players()) {
            if (p == minecraft.player) continue;
            if (!SpiritMobilityHandler.isOnSpiritPlane(p)) continue;
            minecraft.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    p.getX(), p.getY() + p.getBbHeight() * 0.5, p.getZ(),
                    0.0, 0.005, 0.0);
        }
    }
}
