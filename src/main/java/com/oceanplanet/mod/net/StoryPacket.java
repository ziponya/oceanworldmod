package com.oceanplanet.mod.net;

import java.util.function.Supplier;

import com.oceanplanet.mod.client.ClientHooks;

import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

/** Сервер -> клиент: показать предысторию и обучение (при первом входе). */
public final class StoryPacket {
    public static void encode(StoryPacket msg, PacketBuffer buf) {}

    public static StoryPacket decode(PacketBuffer buf) {
        return new StoryPacket();
    }

    public static void handle(StoryPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHooks::showStory));
        ctx.get().setPacketHandled(true);
    }
}
