package me.peanut.hydrogen.injection.mixins.client;

import com.darkmagician6.eventapi.EventManager;
import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.events.EventKey;
import me.peanut.hydrogen.events.EventMouseClick;
import me.peanut.hydrogen.events.EventTick;
import me.peanut.hydrogen.file.files.*;
import me.peanut.hydrogen.file.files.deprecated.KeybindFile;
import me.peanut.hydrogen.file.files.deprecated.ModuleFile;
import me.peanut.hydrogen.file.files.deprecated.VisibleFile;
import me.peanut.hydrogen.file.files.deprecated.*;
import me.peanut.hydrogen.injection.interfaces.IMixinMinecraft;
import me.peanut.hydrogen.module.modules.gui.ClickGUI;
import me.peanut.hydrogen.module.modules.player.BedAura;
import me.peanut.hydrogen.settings.Setting;
import me.peanut.hydrogen.utils.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.main.GameConfiguration;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.Session;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.*;

@Mixin(Minecraft.class)
@SideOnly(Side.CLIENT)
public class MixinMinecraft implements IMixinMinecraft {
    @Shadow
    public GuiScreen currentScreen;

    @Shadow
    @Mutable
    public Session session;

    @Shadow
    private int leftClickCounter;

    @Unique
    private boolean hydrogen$repeatingAttack;

    private long lastFrame;

    public MixinMinecraft() {
        this.lastFrame = this.getTime();
    }

    public long getTime() {
        return Sys.getTime() * 1000L / Sys.getTimerResolution();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void minecraftConstructor(GameConfiguration gameConfig, CallbackInfo ci) {
        new Hydrogen();
    }

    @Inject(method = "startGame", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;ingameGUI:Lnet/minecraft/client/gui/GuiIngame;", shift = At.Shift.AFTER))
    private void startGame(CallbackInfo ci) {
        Hydrogen.getClient().startClient();
        ModuleConfig moduleConfig = new ModuleConfig();
        SettingsConfig settingsConfig = new SettingsConfig();
        ClickGuiConfig clickGuiConfig = new ClickGuiConfig();
        if(Hydrogen.getClient().hasNewFiles) {
            moduleConfig.loadConfig();
            settingsConfig.loadConfig();
            clickGuiConfig.loadConfig();
        } else {
            KeybindFile.loadKeybinds();
            VisibleFile.loadState();
            ModuleFile.loadModules();
            ClickGuiFile.loadClickGui();
            SettingsButtonFile.loadState();
            SettingsComboBoxFile.loadState();
            SettingsSliderFile.loadState();
            TextFile.loadState();
        }
        ClickGUI menu = Hydrogen.getClient().moduleManager.getModule(ClickGUI.class);
        if (menu.getKeybind() == Keyboard.KEY_LSHIFT
                && Minecraft.getMinecraft().gameSettings.keyBindSneak.getKeyCode() == Keyboard.KEY_LSHIFT) {
            menu.setKeyBind(Keyboard.KEY_RSHIFT);
        }
    }

    @Redirect(method = "sendClickBlockToController", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;resetBlockRemoving()V"))
    private void resetManualBlockBreaking(PlayerControllerMP controller) {
        Hydrogen client = Hydrogen.getClient();
        BedAura aura = client == null || client.panic || BedAura.pos == null ? null : client.moduleManager.getModule(BedAura.class);
        if (aura == null || !aura.isBreakingWith(controller)) {
            controller.resetBlockRemoving();
        }
    }

    @Inject(method = "runGameLoop", at = @At("HEAD"))
    private void runGameLoopDeltaTime(CallbackInfo ci) {
        long currentTime = this.getTime();
        int deltaTime = (int)(currentTime - this.lastFrame);
        this.lastFrame = currentTime;
        Utils.deltaTime = deltaTime;
        Hydrogen client = Hydrogen.getClient();
        if (client != null && client.performance != null) {
            client.performance.onFrame();
        }
    }

    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;dispatchKeypresses()V", shift = At.Shift.AFTER))
    private void onKey(CallbackInfo ci) {
        if (Keyboard.getEventKeyState() && currentScreen == null && !Hydrogen.getClient().panic) {
            EventManager.call(new EventKey(Keyboard.getEventKey() == 0 ? Keyboard.getEventCharacter() + 256 : Keyboard.getEventKey()));
        }
    }

    @Inject(method = "clickMouse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;attackEntity(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/entity/Entity;)V"))
    public void clickMouse(CallbackInfo ci) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!hydrogen$repeatingAttack && !Hydrogen.getClient().panic && GameSettings.isKeyDown(mc.gameSettings.keyBindAttack)) {
            EventManager.call(new EventMouseClick(mc.objectMouseOver.entityHit));
        }
    }

    @Override
    public void hydrogen$repeatAttackClick() {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.objectMouseOver == null) {
            return;
        }
        // A miss starts a vanilla delay for held attack. Each repeat is a separate click.
        int manualClickDelay = leftClickCounter;
        leftClickCounter = 0;
        hydrogen$repeatingAttack = true;
        try {
            mc.clickMouse();
        } finally {
            hydrogen$repeatingAttack = false;
            leftClickCounter = manualClickDelay;
        }
    }

    @Inject(method = "shutdown", at = @At("HEAD"))
    private void onShutdown(CallbackInfo ci) {
        if(!Hydrogen.getClient().panic) {
            Hydrogen.getClient().stopClient();
        }
    }

    @Inject(method = "runTick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;joinPlayerCounter:I", shift = At.Shift.BEFORE))
    private void onTick(final CallbackInfo callbackInfo) {
        if(!Hydrogen.getClient().panic) {
            EventTick e = new EventTick();
            EventManager.call(e);
        }
    }

    @Override
    public Session getSession() {
        return session;
    }

    @Override
    public void setSession(Session session) {
        this.session = session;
    }


}
