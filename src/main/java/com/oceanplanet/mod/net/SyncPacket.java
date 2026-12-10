package com.oceanplanet.mod.net;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.oceanplanet.mod.client.ClientHooks;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

/** Сервер -> клиент: данные для HUD и экрана достижений. */
public final class SyncPacket {
    public final boolean planet;
    public final int water;
    public final int lava;
    public final List<String> earned;

    public SyncPacket(boolean planet, int water, int lava, List<String> earned) {
        this.planet = planet;
        this.water = water;
        this.lava = lava;
        this.earned = earned;
    }

    public static void encode(SyncPacket msg, PacketBuffer buf) {
        buf.writeBoolean(msg.planet);
        buf.writeVarInt(msg.water);
        buf.writeVarInt(msg.lava);
        buf.writeVarInt(msg.earned.size());
        for (String id : msg.earned) {
            buf.writeUtf(id);
        }
    }

    public static SyncPacket decode(PacketBuffer buf) {
        boolean planet = buf.readBoolean();
        int water = buf.readVarInt();
        int lava = buf.readVarInt();
        int n = buf.readVarInt();
        List<String> earned = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            earned.add(buf.readUtf());
        }
        return new SyncPacket(planet, water, lava, earned);
    }

    public static void handle(SyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.sync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
