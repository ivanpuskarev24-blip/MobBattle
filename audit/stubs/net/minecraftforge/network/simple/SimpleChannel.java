package net.minecraftforge.network.simple;

import java.util.*;
import java.util.function.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Test stub of Forge's SimpleChannel. send() encodes the message with the encoder registered through messageBuilder(),
 * synchronously on the calling thread (as Forge does in toVanillaPacket) and records the result.
 */
public class SimpleChannel {
    public record Sent(UUID player, Object message, byte[] bytes) {}
    private final Map<Class<?>, BiConsumer<Object, FriendlyByteBuf>> encoders = new HashMap<>();
    public final List<Sent> sent = new ArrayList<>();
    public final List<Object> sentToServer = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public <MSG> MessageBuilder<MSG> messageBuilder(Class<MSG> type, int id, NetworkDirection dir) { return new MessageBuilder<>(type); }

    public class MessageBuilder<MSG> {
        private final Class<MSG> type;
        MessageBuilder(Class<MSG> t) { type = t; }
        @SuppressWarnings("unchecked")
        public MessageBuilder<MSG> encoder(BiConsumer<MSG, FriendlyByteBuf> e) { encoders.put(type, (BiConsumer<Object, FriendlyByteBuf>) (BiConsumer<?, ?>) e); return this; }
        public MessageBuilder<MSG> decoder(Function<FriendlyByteBuf, MSG> d) { return this; }
        public MessageBuilder<MSG> consumerMainThread(BiConsumer<MSG, Supplier<NetworkEvent.Context>> c) { return this; }
        public void add() {}
    }

    public <MSG> void send(PacketDistributor.PacketTarget target, MSG message) {
        BiConsumer<Object, FriendlyByteBuf> enc = encoders.get(message.getClass());
        if (enc == null) throw new IllegalStateException("No encoder registered for " + message.getClass());
        FriendlyByteBuf buf = new FriendlyByteBuf();
        enc.accept(message, buf);                       // may throw EncoderException exactly like Forge's toVanillaPacket
        sent.add(new Sent(target.player.get().getUUID(), message, buf.toByteArray()));
    }
    public <MSG> void sendToServer(MSG message) { sentToServer.add(message); }
}
