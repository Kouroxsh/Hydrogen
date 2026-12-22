package me.peanut.hydrogen.ui.clickgui.component.components.sub;

import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.font.FontHelper;
import me.peanut.hydrogen.ui.clickgui.ClickGui;
import me.peanut.hydrogen.ui.clickgui.component.Component;
import me.peanut.hydrogen.ui.clickgui.component.components.Button;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.awt.Color;

public class KeybindButton extends Component {

    private final Button parent;
    private boolean hovered;
    private boolean binding;
    private int pendingKey = Keyboard.KEY_NONE;
    private int offset;

    public KeybindButton(Button button, int offset) {
        this.parent = button;
        this.offset = offset;
    }

    @Override
    public void setOff(int newOff) {
        offset = newOff;
    }

    @Override
    public void renderComponent() {
        int x = parent.parent.getX();
        int y = parent.parent.getY() + offset;
        int right = x + parent.parent.getWidth();
        Gui.drawRect(x, y, x + 2, y + 12, 0x88111111);
        Gui.drawRect(x + 2, y, right, y + 12, hovered ? 0x99000000 : 0x88000000);

        String label = binding ? (pendingKey == Keyboard.KEY_NONE ? "Press a key" : "Press again") : "Keybind";
        String value = binding ? "" : GameSettings.getKeyDisplayString(parent.mod.getKeybind());
        GL11.glPushMatrix();
        try {
            GL11.glScalef(0.75F, 0.75F, 1);
            float left = (x + 7) / 0.75F;
            float end = (right - 2) / 0.75F;
            float baseline = (y + 2) / 0.75F;
            if ("TTF".equalsIgnoreCase(Hydrogen.getClient().settingsManager.getSettingByName("Font Type").getMode())) {
                FontHelper.verdana.drawStringWithShadow(label, left, baseline, Color.WHITE);
                FontHelper.verdana.drawStringWithShadow(value, end - FontHelper.verdana.getStringWidth(value), baseline, Color.WHITE);
            } else {
                FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
                font.drawStringWithShadow(label, left, baseline + 2, -1);
                font.drawStringWithShadow(value, end - font.getStringWidth(value), baseline + 2, -1);
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    public void updateComponent(int mouseX, int mouseY) {
        hovered = isMouseOnButton(mouseX, mouseY);
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int button) {
        if (parent.open && isMouseOnButton(mouseX, mouseY)) {
            if (button == 0) {
                binding = !binding;
                pendingKey = Keyboard.KEY_NONE;
                return;
            }
            if (button == 1) {
                parent.mod.unbindKeyBind();
            }
        }
        cancelInput();
    }

    @Override
    public void cancelInput() {
        binding = false;
        pendingKey = Keyboard.KEY_NONE;
    }

    @Override
    public void keyTyped(char typedChar, int key) {
        if (!binding || key == Keyboard.KEY_NONE || Keyboard.isRepeatEvent()) {
            return;
        }
        ClickGui gui = Hydrogen.getClient().clickgui;
        String conflict = gui.keyConflict(parent.mod, key);
        if (conflict != null && pendingKey != key) {
            pendingKey = key;
            gui.notifyKeyConflict(GameSettings.getKeyDisplayString(key), conflict);
            return;
        }
        parent.mod.setKeyBind(key);
        gui.clearKeyNotice();
        cancelInput();
    }

    private boolean isMouseOnButton(int x, int y) {
        int left = parent.parent.getX();
        int top = parent.parent.getY() + offset;
        return x >= left && x < left + parent.parent.getWidth() && y >= top && y < top + 12;
    }
}
