package me.peanut.hydrogen.module.modules.player;

import com.darkmagician6.eventapi.EventTarget;
import me.peanut.hydrogen.events.EventPacket;
import me.peanut.hydrogen.events.EventUpdate;
import me.peanut.hydrogen.module.Category;
import me.peanut.hydrogen.module.Info;
import me.peanut.hydrogen.module.Module;
import me.peanut.hydrogen.utils.TimeUtils;
import net.minecraft.network.Packet;
import net.minecraft.network.play.client.C00PacketKeepAlive;
import net.minecraft.client.network.NetHandlerPlayClient;
import me.peanut.hydrogen.settings.Setting;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Created by peanut on 19/12/2021
 */
@Info(name = "PingSpoof", category = Category.Player, description = "Modifies your ping to a given value")
public class PingSpoof extends Module {

    private final HashMap<Packet<?>, Long> packetsMap;

    private NetHandlerPlayClient queuedConnection;

    public PingSpoof() {
        this.packetsMap = new HashMap<Packet<?>, Long>();
        addSetting(new Setting("Max. Delay", this, 1000, 0, 5000, true));
        addSetting(new Setting("Min. Delay", this, 500, 0, 5000, true));
    }

    @EventTarget
    public void onPacket(EventPacket event) {
        if (!(event.getPacket() instanceof C00PacketKeepAlive) || event.isCancelled()) {
            return;
        }
        int minDelay = (int) h2.settingsManager.getSettingByName(this, "Min. Delay").getValue();
        int maxDelay = (int) h2.settingsManager.getSettingByName(this, "Max. Delay").getValue();
        if (minDelay < 0 || minDelay > maxDelay) {
            return;
        }
        Packet<?> packet = event.getPacket();
        synchronized (this.packetsMap) {
            NetHandlerPlayClient connection = mc.getNetHandler();
            if (!isEnabled() || connection == null) {
                return;
            }
            if (connection != queuedConnection) {
                this.packetsMap.clear();
                queuedConnection = connection;
            }
            if (!this.packetsMap.containsKey(packet)) {
                this.packetsMap.put(packet, System.currentTimeMillis() + TimeUtils.randomDelay(minDelay, maxDelay));
                event.setCancelled(true);
            }
        }
    }

    @EventTarget
    public void onUpdate(EventUpdate event) {
        try {
            synchronized (this.packetsMap) {
                NetHandlerPlayClient connection = mc.getNetHandler();
                if (connection == null || connection != queuedConnection) {
                    this.packetsMap.clear();
                    queuedConnection = null;
                    return;
                }
                final Iterator<Map.Entry<Packet<?>, Long>> iterator = this.packetsMap.entrySet().iterator();
                while (iterator.hasNext()) {
                    final Map.Entry<Packet<?>, Long> entry = iterator.next();
                    if (entry.getValue() < System.currentTimeMillis()) {
                        connection.addToSendQueue(entry.getKey());
                        iterator.remove();
                    }
                }
            }
        }
        catch (RuntimeException t) {
            t.printStackTrace();
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        synchronized (this.packetsMap) {
            this.packetsMap.clear();
            queuedConnection = null;
        }
    }

}
