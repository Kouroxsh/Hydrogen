package me.peanut.hydrogen.module.modules.combat;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventUpdate;
import me.peanut.hydrogen.injection.interfaces.IMixinMinecraft;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.module.modules.player.NoSwing;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.utils.TimeUtils;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

@Info(name = "AutoClicker", description = "Repeats left or right clicks while held", category = Category.Combat)
public class AutoClicker extends Module {

    private static final String LEFT = "Left Click";
    private static final String RIGHT = "Right Click";
    private static final String BOTH = "Both";

    private final Setting type = new Setting("Type", this, LEFT, new ArrayList<>(Arrays.asList(LEFT, RIGHT, BOTH)));
    private final Setting minCps = new Setting("Min. CPS", this, 4, 1, 20, true);
    private final Setting maxCps = new Setting("Max. CPS", this, 8, 1, 20, true);
    private long nextLeftClick;
    private long nextRightClick;

    public AutoClicker() {
        addSetting(type);
        addSetting(minCps);
        addSetting(maxCps);
    }

    @Override
    public void onEnable() {
        nextLeftClick = 0;
        nextRightClick = 0;
        super.onEnable();
    }

    boolean handlesLeftClick() {
        String mode = type.getMode();
        return isEnabled() && (LEFT.equalsIgnoreCase(mode) || BOTH.equalsIgnoreCase(mode));
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        if (!isEnabled() || mc.theWorld == null || mc.thePlayer == null || !mc.thePlayer.isEntityAlive()
                || mc.playerController == null || mc.currentScreen != null || !mc.inGameHasFocus
                || mc.getRenderViewEntity() != mc.thePlayer) {
            return;
        }

        long now = TimeUtils.getCurrentMS();
        if (handlesLeftClick() && mc.gameSettings.keyBindAttack.isKeyDown() && now >= nextLeftClick) {
            MovingObjectPosition hit = mc.objectMouseOver;
            boolean clicked = ((IMixinMinecraft) mc).hydrogen$repeatAttackClick();
            if (!clicked && !mc.thePlayer.isSwingInProgress
                    && (hit == null || hit.typeOfHit == MovingObjectPosition.MovingObjectType.MISS)) {
                swingInAir();
            }
            nextLeftClick = now + clickInterval();
        }

        String mode = type.getMode();
        if ((RIGHT.equalsIgnoreCase(mode) || BOTH.equalsIgnoreCase(mode)) && now >= nextRightClick
                && mc.currentScreen == null && !mc.thePlayer.isUsingItem()
                && GameSettings.isKeyDown(mc.gameSettings.keyBindUseItem)) {
            mc.rightClickMouse();
            nextRightClick = now + clickInterval();
        }
    }

    private void swingInAir() {
        Module noSwing = h2.moduleManager.getModule(NoSwing.class);
        if (noSwing == null || !noSwing.isEnabled()) {
            // Keep the empty swing visible during Minecraft's miss cooldown.
            mc.thePlayer.swingProgressInt = -1;
            mc.thePlayer.isSwingInProgress = true;
        }
    }

    private long clickInterval() {
        int first = MathHelper.clamp_int((int) minCps.getValue(), 1, 20);
        int second = MathHelper.clamp_int((int) maxCps.getValue(), 1, 20);
        int cps = ThreadLocalRandom.current().nextInt(Math.min(first, second), Math.max(first, second) + 1);
        return Math.round(1000.0 / cps);
    }
}
