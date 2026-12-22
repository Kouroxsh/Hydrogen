package me.peanut.hydrogen.file.files;

import com.google.gson.*;
import me.peanut.hydrogen.Hydrogen;
import me.peanut.hydrogen.ui.clickgui.ClickGui;
import me.peanut.hydrogen.ui.clickgui.component.Frame;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by peanut on 05/01/2022
 */
public class ClickGuiConfig {

    private final File clickGuiFile;

    public ClickGuiConfig() {
        this.clickGuiFile = new File(Hydrogen.getClient().directory + File.separator + "clickgui.json");
    }


    public void saveConfig() {
        try (PrintWriter printWriter = new PrintWriter(new FileWriter(this.clickGuiFile))) {
            final JsonObject jsonObject = new JsonObject();
            for (Frame frame : ClickGui.frames) {
                JsonObject jsonMod = new JsonObject();
                jsonMod.addProperty("posX", frame.getX());
                jsonMod.addProperty("posY", frame.getY());
                jsonMod.addProperty("open", frame.isOpen());
                jsonObject.add(frame.category.name(), jsonMod);
            }
            JsonArray favorites = new JsonArray();
            for (String name : Hydrogen.getClient().clickgui.favoriteNames()) {
                favorites.add(new JsonPrimitive(name));
            }
            jsonObject.add("favorites", favorites);
            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            printWriter.println(gson.toJson(jsonObject));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void loadConfig() {
        if (!clickGuiFile.isFile()) {
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(this.clickGuiFile))) {
            JsonParser jsonParser = new JsonParser();
            JsonElement jsonElement = jsonParser.parse(reader);
            if (!jsonElement.isJsonObject()) {
                return;
            }
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            for (Frame frame : ClickGui.frames) {
                JsonElement panel = jsonObject.get(frame.category.name());
                if (panel == null || !panel.isJsonObject()) {
                    continue;
                }
                JsonElement open = panel.getAsJsonObject().get("open");
                if (open != null && open.isJsonPrimitive() && open.getAsJsonPrimitive().isBoolean()) {
                    frame.setOpen(open.getAsBoolean());
                }
            }
            List<String> names = new ArrayList<>();
            JsonElement favorites = jsonObject.get("favorites");
            if (favorites != null && favorites.isJsonArray()) {
                for (JsonElement name : favorites.getAsJsonArray()) {
                    if (name.isJsonPrimitive() && name.getAsJsonPrimitive().isString()) {
                        names.add(name.getAsString());
                    }
                }
            }
            Hydrogen.getClient().clickgui.loadFavorites(names);
        } catch (IOException | JsonParseException e) {
            e.printStackTrace();
        }
    }
}
