package me.peanut.hydrogen.module.modules.combat;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventUpdate;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.utils.TimeUtils;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MathHelper;

import java.util.concurrent.ThreadLocalRandom;

@Info(name = "TriggerBot", description = "Attacks when hovering over an enemy", category = Category.Combat)
public class TriggerBot extends Module {

    private final Setting cps = new Setting("CPS", this, 9, 1, 20, true);
    private final Setting randomMs = new Setting("Random MS", this, 5, 0, 250, true);
    private final Setting weaponOnly = new Setting("Weapon Only", this, false);
    private final Setting playersOnly = new Setting("Players Only", this, false);
    private final Setting holdAttack = new Setting("Hold Attack", this, false);
    private final Setting pauseWhenUsingItem = new Setting("Pause When Using", this, true);
    private long nextAttack;

    public TriggerBot() {
        addSetting(cps);
        addSetting(randomMs);
        addSetting(weaponOnly);
        addSetting(playersOnly);
        addSetting(holdAttack);
        addSetting(pauseWhenUsingItem);
    }

    @Override
    public void onEnable() {
        nextAttack = 0;
        super.onEnable();
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        if (mc.thePlayer == null || !mc.thePlayer.isEntityAlive() || mc.playerController == null
                || mc.playerController.isSpectator() || mc.currentScreen != null || !mc.inGameHasFocus
                || mc.getRenderViewEntity() != mc.thePlayer
                || (pauseWhenUsingItem.isEnabled() && (mc.thePlayer.isUsingItem() || mc.gameSettings.keyBindUseItem.isKeyDown()))
                || (weaponOnly.isEnabled() && !hasWeapon())) {
            return;
        }

        if (mc.gameSettings.keyBindAttack.isKeyDown()) {
            AutoClicker autoClicker = h2.moduleManager.getModule(AutoClicker.class);
            if (autoClicker != null && autoClicker.handlesLeftClick()) {
                return;
            }
        } else if (holdAttack.isEnabled()) {
            return;
        }

        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY
                || !(hit.entityHit instanceof EntityLivingBase) || hit.entityHit == mc.thePlayer
                || !hit.entityHit.isEntityAlive() || hit.entityHit.worldObj != mc.theWorld
                || (playersOnly.isEnabled() && !(hit.entityHit instanceof EntityPlayer))) {
            return;
        }

        long now = TimeUtils.getCurrentMS();
        if (now < nextAttack) {
            return;
        }

        mc.thePlayer.swingItem();
        mc.playerController.attackEntity(mc.thePlayer, hit.entityHit);
        int jitter = ThreadLocalRandom.current().nextInt(MathHelper.clamp_int((int) randomMs.getValue(), 0, 250) + 1);
        nextAttack = now + Math.round(1000.0 / MathHelper.clamp_int((int) cps.getValue(), 1, 20)) + jitter;
    }

    private boolean hasWeapon() {
        ItemStack held = mc.thePlayer.getHeldItem();
        return held != null && (held.getItem() instanceof ItemSword || held.getItem() instanceof ItemAxe
                || held.getItem() instanceof ItemPickaxe);
    }
}
