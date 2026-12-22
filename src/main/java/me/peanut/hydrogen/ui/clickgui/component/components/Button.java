package me.peanut.hydrogen.ui.clickgui.component.components;

import java.awt.*;
import java.util.ArrayList;

import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.ui.clickgui.component.components.sub.*;
import me.peanut.hydrogen.font.FontHelper;
import me.peanut.hydrogen.utils.RenderUtil;
import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.ui.clickgui.ClickGui;
import me.peanut.hydrogen.ui.clickgui.component.Component;
import me.peanut.hydrogen.ui.clickgui.component.Frame;
import me.peanut.hydrogen.settings.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.StringUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class Button extends Component {

    public static final int FAVORITE_WIDTH = 12;
    private static final Color ACTIVE_TEXT = new Color(255, 233, 181);

	public final Module mod;
	public final Frame parent;
	public int offset;
	private boolean isHovered;
	public final ArrayList<Component> subcomponents;
	public boolean open;
	public final int height;

	
	public Button(Module mod, Frame parent, int offset) {
		this.mod = mod;
		this.parent = parent;
		this.offset = offset;
		this.subcomponents = new ArrayList<Component>();
		this.open = false;
		height = 12;
		int opY = offset + 12;
		if(Hydrogen.getClient().settingsManager.getSettingsByMod(mod) != null) {
			for(Setting s : Hydrogen.getClient().settingsManager.getSettingsByMod(mod)){
				if(s.isModeMode()){
					this.subcomponents.add(new ModeButton(s, this, mod, opY));
					opY += 12;
				}
				if(s.isModeSlider()){
					this.subcomponents.add(new SliderButton(s, this, opY));
					opY += 12;
				}
				if(s.isModeButton()){
					this.subcomponents.add(new CheckboxButton(s, this, opY));
					opY += 12;
				}
				if(s.isModeText()) {
					this.subcomponents.add(new TextButton(s, this, mod, opY));
					opY += 12;
				}
			}
		}
		this.subcomponents.add(new VisibleButton(this, mod, opY));
		this.subcomponents.add(new KeybindButton(this, opY + 12));
	}

	@Override
	public void setOff(int newOff) {
		offset = newOff;
		int opY = offset + 12;
		for(Component comp : this.subcomponents) {
			comp.setOff(opY);
			opY += 12;
		}
	}
	
    public void renderRows(int top, int bottom, boolean ttf) {
        Minecraft mc = Minecraft.getMinecraft();
        int x = parent.getX();
        int y = parent.getY() + offset;
        int right = x + parent.getWidth();
        if (y + height > top) {
            boolean enabled = mod.isEnabled();
            int shade = enabled ? (isHovered ? 0xa8000000 : 0x85000000) : (isHovered ? 0x7b000000 : 0x5c000000);
            RenderUtil.rect(x, y, right, y + height, shade);

            FontRenderer font = mc.fontRendererObj;
            boolean favorite = Hydrogen.getClient().clickgui.isFavorite(mod);
            font.drawStringWithShadow("*", x + 3, y + 3, favorite ? 0xffffe9b5 : 0xff777777);
            font.drawStringWithShadow(open ? "v" : ">", right - 9, y + 2, 0xffffe9b5);

            String key = mod.getKeybind() == Keyboard.KEY_NONE ? "" : GameSettings.getKeyDisplayString(mod.getKeybind());
            if (key == null) {
                key = Integer.toString(mod.getKeybind());
            }
            key = font.trimStringToWidth(key, 28);
            int keyWidth = key.isEmpty() ? 0 : (int) Math.ceil(font.getStringWidth(key) * 0.75) + 3;
            int nameWidth = right - x - FAVORITE_WIDTH - 12 - keyWidth;
            String name = mod.getName();
            FontRenderer nameFont = ttf ? FontHelper.sf_l : font;
            if (nameFont.getStringWidth(name) > nameWidth) {
                name = nameFont.trimStringToWidth(StringUtils.stripControlCodes(name), nameWidth - nameFont.getStringWidth("...")) + "...";
            }
            if (ttf) {
                FontHelper.sf_l.drawStringWithShadow(name, x + FAVORITE_WIDTH, y, enabled ? ACTIVE_TEXT : Color.WHITE);
            } else {
                font.drawStringWithShadow(name, x + FAVORITE_WIDTH, y + 2, enabled ? 0xffffe9b5 : 0xffffffff);
            }
            if (!key.isEmpty()) {
                GL11.glPushMatrix();
                try {
                    GL11.glScalef(0.75F, 0.75F, 1);
                    font.drawStringWithShadow(key, (right - 13) / 0.75F - font.getStringWidth(key),
                            (y + 3) / 0.75F, 0xffb7becb);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        }

        if (open) {
            int rowY = y + height;
            for (Component component : subcomponents) {
                if (rowY >= bottom) {
                    break;
                }
                if (rowY + height > top) {
                    component.renderComponent();
                }
                rowY += height;
            }
            RenderUtil.rect(x + 2, y + height, x + 3, y + getHeight(), ClickGui.color);
        }
    }

	@Override
	public int getHeight() {
		if(this.open) {
			return (12 * (this.subcomponents.size() + 1));
		}
		return 12;
	}
	
	@Override
	public void updateComponent(int mouseX, int mouseY) {
		this.isHovered = isMouseOnButton(mouseX, mouseY);
		if(this.open) {
			for(Component comp : this.subcomponents) {
				comp.updateComponent(mouseX, mouseY);
			}
		}
	}
	
	@Override
	public void mouseClicked(int mouseX, int mouseY, int button) {
		if(isMouseOnButton(mouseX, mouseY)) {
			cancelInput();
			boolean onChevron = mouseX >= parent.getX() + parent.getWidth() - 13;
            if (button == 0 && mouseX < parent.getX() + FAVORITE_WIDTH) {
                Hydrogen.getClient().clickgui.toggleFavorite(mod);
            } else if (button == 1 || (button == 0 && onChevron)) {
				this.open = !this.open;
				this.parent.expand(this);
			} else if (button == 0) {
				this.mod.toggle();
			}
			return;
		}
		if (this.open) {
			for(Component comp : this.subcomponents) {
				comp.mouseClicked(mouseX, mouseY, button);
			}
		}
	}
	
	@Override
	public void mouseReleased(int mouseX, int mouseY, int mouseButton) {
		for(Component comp : this.subcomponents) {
			comp.mouseReleased(mouseX, mouseY, mouseButton);
		}
	}
	
	@Override
	public void keyTyped(char typedChar, int key) {
		if (this.open) {
			for(Component comp : this.subcomponents) {
				comp.keyTyped(typedChar, key);
			}
		}
	}

	@Override
	public void cancelInput() {
		this.subcomponents.forEach(Component::cancelInput);
	}
	
	public boolean isMouseOnButton(int x, int y) {
		return x >= parent.getX() && x < parent.getX() + parent.getWidth() && y >= this.parent.getY() + this.offset && y < this.parent.getY() + 12 + this.offset;
	}
}
