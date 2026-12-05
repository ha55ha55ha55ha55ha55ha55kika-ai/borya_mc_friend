package net.donila.friend.debug;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import net.donila.friend.McFriend;

public record TraceMode(boolean on) implements CustomPayload {
   public static final CustomPayload.Id<TraceMode> TYPE = new CustomPayload.Id(McFriend.id("trace_mode"));
   public static final PacketCodec<PacketByteBuf, TraceMode> CODEC = CustomPayload.codecOf(TraceMode::write, TraceMode::read);

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.method_52964(this.on);
   }

   private static TraceMode read(PacketByteBuf buf) {
      return new TraceMode(buf.readBoolean());
   }
}
