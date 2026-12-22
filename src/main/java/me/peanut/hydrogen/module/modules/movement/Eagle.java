package me.peanut.hydrogen.module.modules.movement;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventMovementInput;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovementInput;
import org.lwjgl.input.Keyboard;

@Info(name = "FastBridge", description = "Sneaks near the edge while bridging", category = Category.Movement, keybind = Keyboard.KEY_Y)
public class Eagle extends Module {

    private static final double EDGE_LOOKAHEAD = 0.12;
    private static final double SUPPORT_DEPTH = 0.08;
    private static final double CENTER_PROBE_HALF_WIDTH = 0.03;

    @EventTarget
    public void onMovementInput(EventMovementInput event) {
        EntityPlayerSP player = event.player;
        MovementInput input = event.input;
        if (input.sneak || input.jump || mc.currentScreen != null || !mc.inGameHasFocus
                || mc.getRenderViewEntity() != player || !player.onGround || player.capabilities.isFlying) {
            return;
        }

        ItemStack held = player.getHeldItem();
        double movement = Math.hypot(input.moveForward, input.moveStrafe);
        if (held == null || held.stackSize <= 0 || !(held.getItem() instanceof ItemBlock) || movement == 0) {
            return;
        }

        float yaw = player.rotationYaw * (float) Math.PI / 180.0F;
        double directionX = (input.moveStrafe * MathHelper.cos(yaw) - input.moveForward * MathHelper.sin(yaw)) / movement;
        double directionZ = (input.moveForward * MathHelper.cos(yaw) + input.moveStrafe * MathHelper.sin(yaw)) / movement;
        double speed = player.motionX * directionX + player.motionZ * directionZ;
        double lookahead = Math.max(EDGE_LOOKAHEAD, Math.min(0.38, speed + SUPPORT_DEPTH));
        AxisAlignedBB box = player.getEntityBoundingBox();
        double x = (box.minX + box.maxX) * 0.5 + directionX * lookahead;
        double z = (box.minZ + box.maxZ) * 0.5 + directionZ * lookahead;
        // Check the projected center before the trailing edge of the hitbox leaves the block.
        AxisAlignedBB support = new AxisAlignedBB(x - CENTER_PROBE_HALF_WIDTH, box.minY - SUPPORT_DEPTH, z - CENTER_PROBE_HALF_WIDTH,
                x + CENTER_PROBE_HALF_WIDTH, box.minY, z + CENTER_PROBE_HALF_WIDTH);
        if (player.worldObj.getCollidingBoundingBoxes(player, support).isEmpty()) {
            input.sneak = true;
            input.moveForward *= 0.3F;
            input.moveStrafe *= 0.3F;
        }
    }
}
