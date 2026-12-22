package me.peanut.hydrogen.ui.clickgui.component;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.font.FontUtil;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.ui.clickgui.ClickGui;
import me.peanut.hydrogen.ui.clickgui.component.components.Button;
import me.peanut.hydrogen.utils.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.util.StringUtils;
import org.lwjgl.opengl.GL11;

public class Frame {

    public static final int WIDTH = 100;
    public final Category category;
    public final int barHeight = 13;
    private final List<Button> components = new ArrayList<>();
    private final List<Button> matches = new ArrayList<>();
    private boolean open = true;
    private boolean filtering;
    private int x;
    private int y;
    private int viewportHeight;
    private int contentHeight;
    private int scroll;

    public Frame(Category category) {
        this.category = category;
        for (Module mod : Hydrogen.getClient().moduleManager.getModulesInCategory(category)) {
            components.add(new Button(mod, this, 0));
        }
        filter("", false, false, Collections.emptySet(), true);
    }

    public void filter(String query, boolean enabledOnly, boolean favoritesOnly, Set<String> favorites, boolean resetScroll) {
        cancelInput();
        filtering = !query.isEmpty() || enabledOnly || favoritesOnly;
        matches.clear();
        for (Button button : components) {
            String name = button.mod.getName();
            if ((!enabledOnly || button.mod.isEnabled()) && (!favoritesOnly || favorites.contains(name))
                    && (query.isEmpty() || StringUtils.stripControlCodes(name).toLowerCase(Locale.ROOT).contains(query))) {
                matches.add(button);
            }
        }
        if (resetScroll) {
            scroll = 0;
        }
        refresh();
    }

    public boolean hasMatches() {
        return !matches.isEmpty();
    }

    public void layout(int x, int y, int height) {
        this.x = x;
        this.y = y;
        viewportHeight = Math.max(0, height - barHeight);
        refresh();
    }

    public void renderFrame(int scale, int mouseX, int mouseY, int color, boolean ttf) {
        Minecraft mc = Minecraft.getMinecraft();
        int top = y + barHeight;
        RenderUtil.rect(x - 2, y - 2, x + WIDTH + 2, top, color);

        if (ttf) {
            FontUtil.drawTotalCenteredStringWithShadowVerdana(category.name(), x + WIDTH / 2, y + 4, Color.WHITE);
        } else {
            FontUtil.drawTotalCenteredStringWithShadowMC(category.name(), x + WIDTH / 2, y + 6, -1);
        }
        mc.fontRendererObj.drawStringWithShadow(showContents() ? "-" : "+", x + WIDTH - 9, y + 2, -1);

        int height = visibleHeight();
        if (height == 0) {
            return;
        }

        boolean hovered = isWithinContent(mouseX, mouseY);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * scale, Math.max(0, mc.displayHeight - (top + height) * scale), WIDTH * scale, height * scale);
        try {
            for (Button button : matches) {
                int row = y + button.offset;
                if (row < top + height && row + button.getHeight() > top) {
                    button.updateComponent(hovered ? mouseX : -1, hovered ? mouseY : -1);
                    button.renderRows(top, top + height, ttf);
                }
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
        if (contentHeight > height) {
            int thumbHeight = Math.max(3, height * height / contentHeight);
            int thumbTop = top + scroll * (height - thumbHeight) / (contentHeight - height);
            RenderUtil.rect(x + WIDTH - 2, thumbTop, x + WIDTH, thumbTop + thumbHeight, ClickGui.color);
        }
    }

    public Button hoveredButton(int mouseX, int mouseY) {
        if (isWithinContent(mouseX, mouseY)) {
            for (Button button : matches) {
                if (button.isMouseOnButton(mouseX, mouseY)) {
                    return button;
                }
            }
        }
        return null;
    }

    public void click(int mouseX, int mouseY, int button) {
        if (isWithinHeader(mouseX, mouseY)) {
            cancelInput();
            if (button <= 1 && !filtering) {
                setOpen(!open);
            }
            return;
        }

        Button selected = null;
        for (Button row : matches) {
            int rowY = y + row.offset;
            if (mouseY >= rowY && mouseY < rowY + row.getHeight()) {
                selected = row;
            } else {
                row.cancelInput();
            }
        }
        if (selected != null) {
            selected.updateComponent(mouseX, mouseY);
            selected.mouseClicked(mouseX, mouseY, button);
        }
    }

    public void expand(Button selected) {
        for (Button button : components) {
            if (button != selected) {
                button.open = false;
                button.cancelInput();
            }
        }
        refresh();
        if (selected.open) {
            int overflow = selected.offset + Math.min(24, selected.getHeight()) - barHeight - viewportHeight;
            if (overflow > 0) {
                scrollBy(overflow);
            }
        }
    }

    public void scrollBy(int movement) {
        scroll += movement;
        refresh();
    }

    public void refresh() {
        contentHeight = 0;
        for (Button button : matches) {
            contentHeight += button.getHeight();
        }
        int maxScroll = Math.max(0, contentHeight - viewportHeight);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        int offset = barHeight - scroll;
        for (Button button : matches) {
            button.setOff(offset);
            offset += button.getHeight();
        }
    }

    public void cancelInput() {
        components.forEach(Button::cancelInput);
    }

    public void keyTyped(char character, int key) {
        if (showContents()) {
            for (Button button : matches) {
                button.keyTyped(character, key);
            }
        }
    }

    public void mouseReleased(int mouseX, int mouseY, int button) {
        for (Button row : matches) {
            row.mouseReleased(mouseX, mouseY, button);
        }
    }

    private boolean showContents() {
        return open || filtering;
    }

    private int visibleHeight() {
        return showContents() ? Math.min(viewportHeight, contentHeight) : 0;
    }

    public boolean isWithinContent(int mouseX, int mouseY) {
        int top = y + barHeight;
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= top && mouseY < top + visibleHeight();
    }

    public boolean isWithinHeader(int mouseX, int mouseY) {
        return mouseX >= x - 2 && mouseX < x + WIDTH + 2 && mouseY >= y - 2 && mouseY < y + barHeight;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return WIDTH;
    }

    public void setX(int x) {
        this.x = x;
    }

    public void setY(int y) {
        this.y = y;
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
        if (!open) {
            cancelInput();
        }
    }
}
