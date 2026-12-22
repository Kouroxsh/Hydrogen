package me.peanut.hydrogen.module.modules.combat;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventMouseClick;
import me.peanut.hydrogen.events.EventTick;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.utils.TimeUtils;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;

import java.util.ArrayList;
import java.util.Arrays;

@Info(name = "SprintReset", category = Category.Combat, description = "Resets sprint on a manual attack")
public class SprintReset extends Module {

    private final Setting swordBlock = new Setting("Sword Block", this, true);
    private final Setting type = new Setting("Type", this, "W Key", new ArrayList<>(Arrays.asList("W Key", "S Key", "D Key")));
    private final Setting delay = new Setting("Delay", this, 500, 100, 2000, false);
    private final Setting held = new Setting("Held", this, 100, 50, 250, false);

    private KeyBinding assistedKey;
    private EntityPlayer attackingPlayer;
    private ItemStack blockingStack;
    private long releaseAt;
    private long nextReset;

    public SprintReset() {
        addSetting(swordBlock);
        addSetting(type);
        addSetting(delay);
        addSetting(held);
    }

    @Override
    public void onEnable() {
        nextReset = 0;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        releaseKey();
        super.onDisable();
    }

    @EventTarget
    public void onAttack(EventMouseClick event) {
        if (!isEnabled() || assistedKey != null || mc.thePlayer == null || !mc.thePlayer.isEntityAlive()
                || mc.currentScreen != null || !mc.inGameHasFocus || !mc.thePlayer.isSprinting()
                || !(event.target instanceof EntityPlayer) || event.target == mc.thePlayer
                || !event.target.isEntityAlive() || mc.thePlayer.getDistanceToEntity(event.target) > 4.0F
                || !mc.thePlayer.canEntityBeSeen(event.target)) {
            return;
        }

        long now = TimeUtils.getCurrentMS();
        if (now < nextReset) {
            return;
        }

        ItemStack stack = mc.thePlayer.getHeldItem();
        blockingStack = swordBlock.isEnabled() && stack != null && stack.getItem() instanceof ItemSword ? stack : null;
        assistedKey = blockingStack != null ? mc.gameSettings.keyBindUseItem : movementKey();
        attackingPlayer = mc.thePlayer;
        KeyBinding.setKeyBindState(assistedKey.getKeyCode(), assistedKey != mc.gameSettings.keyBindForward);
        releaseAt = now + (long) held.getValue();
        nextReset = now + (long) delay.getValue();
    }

    @EventTarget
    public void onUpdate(EventTick event) {
        if (assistedKey != null && (mc.thePlayer != attackingPlayer || !attackingPlayer.isEntityAlive()
                || mc.currentScreen != null || !mc.inGameHasFocus || TimeUtils.getCurrentMS() >= releaseAt
                || (blockingStack != null && mc.thePlayer.getHeldItem() != blockingStack))) {
            releaseKey();
        }
    }

    private KeyBinding movementKey() {
        if ("S Key".equalsIgnoreCase(type.getMode())) {
            return mc.gameSettings.keyBindBack;
        }
        if ("D Key".equalsIgnoreCase(type.getMode())) {
            return mc.gameSettings.keyBindRight;
        }
        return mc.gameSettings.keyBindForward;
    }

    private void releaseKey() {
        if (assistedKey != null) {
            boolean physical = mc.inGameHasFocus && mc.currentScreen == null && GameSettings.isKeyDown(assistedKey);
            KeyBinding.setKeyBindState(assistedKey.getKeyCode(), physical);
            assistedKey = null;
            attackingPlayer = null;
            blockingStack = null;
        }
    }
}
