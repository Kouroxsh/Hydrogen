package me.peanut.hydrogen.module.modules.player;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventUpdate;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.utils.TimeUtils;
import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import java.util.ArrayList;
import java.util.Arrays;

@Info(name = "BedAura", category = Category.Player, description = "Breaks visible beds and other selected blocks")
public class BedAura extends Module {

    public static BlockPos pos;

    private final Setting bed = new Setting("Bed", this, true);
    private final Setting cake = new Setting("Cake", this, false);
    private final Setting egg = new Setting("Egg", this, false);
    private final Setting radius = new Setting("Radius", this, 5, 1, 6, true);
    private final Setting delay = new Setting("Delay", this, 1000, 1, 2000, true);
    private final Setting rotate = new Setting("Rotate", this, "None", new ArrayList<>(Arrays.asList("None", "Yaw")));
    private PlayerControllerMP activeController;
    private WorldClient activeWorld;
    private long nextSearch;

    public BedAura() {
        addSetting(bed);
        addSetting(cake);
        addSetting(egg);
        addSetting(radius);
        addSetting(delay);
        addSetting(rotate);
    }

    @Override
    public void onEnable() {
        nextSearch = 0;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        stopBreaking();
        super.onDisable();
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        if (mc.thePlayer == null || !mc.thePlayer.isEntityAlive() || mc.theWorld == null || mc.playerController == null
                || mc.currentScreen != null || !mc.inGameHasFocus || mc.getRenderViewEntity() != mc.thePlayer
                || mc.playerController.isSpectator() || mc.thePlayer.isUsingItem() || mc.gameSettings.keyBindAttack.isKeyDown()) {
            stopBreaking();
            return;
        }

        if (activeController != null && (activeController != mc.playerController || activeWorld != mc.theWorld)) {
            stopBreaking();
            nextSearch = 0;
        }

        if (!rotate.getOptions().contains(rotate.getMode())) {
            rotate.setMode("None");
        }

        long now = TimeUtils.getCurrentMS();
        if (pos == null && now < nextSearch) {
            return;
        }
        boolean aim = "Yaw".equals(rotate.getMode());
        Vec3 eyes = mc.thePlayer.getPositionEyes(1.0F);
        double reach = Math.min(radius.getValue(), mc.playerController.getBlockReachDistance());
        MovingObjectPosition hit = aim
                ? (pos == null ? findTarget(eyes, reach) : traceTarget(eyes, pos, reach * reach))
                : targetAtCrosshair(eyes, reach);
        if (hit == null) {
            stopBreaking();
            nextSearch = now + (int) delay.getValue();
            return;
        }

        BlockPos target = hit.getBlockPos();
        if (!target.equals(pos)) {
            stopBreaking();
        }
        if (aim) {
            Vec3 offset = hit.hitVec.subtract(eyes);
            mc.thePlayer.rotationYaw = (float) Math.toDegrees(Math.atan2(offset.zCoord, offset.xCoord)) - 90.0F;
            mc.thePlayer.rotationPitch = (float) -Math.toDegrees(Math.atan2(offset.yCoord, Math.hypot(offset.xCoord, offset.zCoord)));
        }

        boolean continuing = target.equals(pos);
        pos = target;
        activeController = mc.playerController;
        activeWorld = mc.theWorld;
        boolean damaged = continuing
                ? activeController.onPlayerDamageBlock(target, hit.sideHit)
                : activeController.clickBlock(target, hit.sideHit);
        if (damaged) {
            mc.thePlayer.swingItem();
        }
        if (!damaged || !isTarget(target)) {
            stopBreaking();
            nextSearch = now + (int) delay.getValue();
        }
    }

    private MovingObjectPosition targetAtCrosshair(Vec3 eyes, double reach) {
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && eyes.squareDistanceTo(hit.hitVec) <= reach * reach && isTarget(hit.getBlockPos())) {
            return hit;
        }
        return null;
    }

    private MovingObjectPosition findTarget(Vec3 eyes, double reach) {
        BlockPos center = new BlockPos(eyes);
        int distance = (int) Math.ceil(reach);
        BlockPos limit = new BlockPos(distance, distance, distance);
        MovingObjectPosition closest = null;
        double maxDistance = reach * reach;
        for (BlockPos candidate : BlockPos.getAllInBox(center.subtract(limit), center.add(limit))) {
            MovingObjectPosition hit = traceTarget(eyes, candidate, maxDistance);
            if (hit != null) {
                closest = hit;
                maxDistance = eyes.squareDistanceTo(hit.hitVec);
            }
        }
        return closest;
    }

    private MovingObjectPosition traceTarget(Vec3 eyes, BlockPos target, double maxDistance) {
        if (!isTarget(target)) {
            return null;
        }
        Vec3 center = new Vec3(target).addVector(0.5, 0.25, 0.5);
        MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(eyes, center);
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && target.equals(hit.getBlockPos()) && eyes.squareDistanceTo(hit.hitVec) <= maxDistance) {
            return hit;
        }
        return null;
    }

    private boolean isTarget(BlockPos target) {
        if (!mc.theWorld.isBlockLoaded(target)) {
            return false;
        }
        Block block = mc.theWorld.getBlockState(target).getBlock();
        return (bed.isEnabled() && block == Blocks.bed)
                || (cake.isEnabled() && block == Blocks.cake)
                || (egg.isEnabled() && block == Blocks.dragon_egg);
    }

    public boolean isBreakingWith(PlayerControllerMP controller) {
        return isEnabled() && activeController == controller && pos != null && activeWorld == mc.theWorld
                && mc.inGameHasFocus && mc.currentScreen == null && !mc.gameSettings.keyBindAttack.isKeyDown();
    }

    private void stopBreaking() {
        if (activeController != null && activeController == mc.playerController && mc.thePlayer != null
                && activeWorld == mc.theWorld && !mc.gameSettings.keyBindAttack.isKeyDown()) {
            activeController.resetBlockRemoving();
        }
        activeController = null;
        activeWorld = null;
        pos = null;
    }
}
