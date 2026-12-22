package me.peanut.hydrogen.module.modules.movement;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventUpdate;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

@Info(name = "BlockClutch", category = Category.Movement, description = "Places a block below you when falling")
public class BlockClutch extends Module {

    private static final EnumFacing[] SUPPORT_SIDES = {
            EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST
    };
    private final Setting range = new Setting("Range", this, 4, 0, 10, true);
    private final Setting autoSwitch = new Setting("Auto Switch", this, true);

    public BlockClutch() {
        addSetting(range);
        addSetting(autoSwitch);
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || !player.isEntityAlive() || mc.theWorld == null || mc.playerController == null
                || mc.currentScreen != null || !mc.inGameHasFocus || mc.getRenderViewEntity() != player
                || player.onGround || player.motionY >= 0 || player.capabilities.isFlying || player.isInWater()
                || player.isInLava() || player.isOnLadder() || mc.playerController.isSpectator()) {
            return;
        }

        BlockPos below = new BlockPos(player).down();
        if (!isReplaceable(below)) {
            return;
        }

        int originalSlot = player.inventory.currentItem;
        int blockSlot = findBlockSlot(player, originalSlot);
        if (blockSlot < 0) {
            return;
        }

        Vec3 eyes = player.getPositionEyes(1.0F);
        ItemStack stack = player.inventory.getStackInSlot(blockSlot);
        int searchRange = (int) range.getValue();
        for (int distance = 0; distance <= searchRange; distance++) {
            for (int depth = 0; depth <= distance; depth++) {
                int horizontal = distance - depth;
                for (int x = -horizontal; x <= horizontal; x++) {
                    int z = horizontal - Math.abs(x);
                    if (tryPlace(player, below.add(x, -depth, z), eyes, stack, blockSlot, originalSlot)
                            || (z != 0 && tryPlace(player, below.add(x, -depth, -z), eyes, stack, blockSlot, originalSlot))) {
                        return;
                    }
                }
            }
        }
    }

    private boolean tryPlace(EntityPlayerSP player, BlockPos target, Vec3 eyes, ItemStack stack, int slot, int previousSlot) {
        if (!isReplaceable(target)) {
            return false;
        }

        ItemBlock item = (ItemBlock) stack.getItem();
        double reach = mc.playerController.getBlockReachDistance();
        for (EnumFacing direction : SUPPORT_SIDES) {
            BlockPos neighbor = target.offset(direction);
            EnumFacing face = direction.getOpposite();
            if (!mc.theWorld.isBlockLoaded(neighbor) || isReplaceable(neighbor)
                    || !item.canPlaceBlockOnSide(mc.theWorld, neighbor, face, player, stack)) {
                continue;
            }

            Vec3 insideFace = new Vec3(neighbor).addVector(
                    0.5 + face.getFrontOffsetX() * 0.499,
                    0.5 + face.getFrontOffsetY() * 0.499,
                    0.5 + face.getFrontOffsetZ() * 0.499);
            if (eyes.squareDistanceTo(insideFace) > reach * reach) {
                continue;
            }
            MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(eyes, insideFace);
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
                    || !neighbor.equals(hit.getBlockPos()) || hit.sideHit != face) {
                continue;
            }

            player.inventory.currentItem = slot;
            boolean placed = false;
            try {
                placed = mc.playerController.onPlayerRightClick(player, mc.theWorld, stack, neighbor, face, hit.hitVec);
            } finally {
                if (!placed) {
                    player.inventory.currentItem = previousSlot;
                }
            }
            if (placed) {
                player.swingItem();
                return true;
            }
        }
        return false;
    }

    private boolean isReplaceable(BlockPos pos) {
        return mc.theWorld.isBlockLoaded(pos) && mc.theWorld.getBlockState(pos).getBlock().isReplaceable(mc.theWorld, pos);
    }

    private int findBlockSlot(EntityPlayerSP player, int currentSlot) {
        if (hasBlocks(player.inventory.getStackInSlot(currentSlot))) {
            return currentSlot;
        }
        if (autoSwitch.isEnabled()) {
            for (int slot = 0; slot < 9; slot++) {
                if (hasBlocks(player.inventory.getStackInSlot(slot))) {
                    return slot;
                }
            }
        }
        return -1;
    }

    private static boolean hasBlocks(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && stack.getItem() instanceof ItemBlock;
    }
}
