package net.donila.friend.wheel;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import net.donila.friend.McFriend;

public record WheelAsk(long смотрю) implements CustomPayload {
   public static final long НИКУДА = Long.MIN_VALUE;
   public static final CustomPayload.Id<WheelAsk> TYPE = new CustomPayload.Id(McFriend.id("wheel_ask"));
   public static final PacketCodec<PacketByteBuf, WheelAsk> CODEC = CustomPayload.codecOf(WheelAsk::write, WheelAsk::read);

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.method_52974(this.смотрю);
   }

   private static WheelAsk read(PacketByteBuf buf) {
      return new WheelAsk(buf.readLong());
   }
}
