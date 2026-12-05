package net.donila.friend.debug;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import net.donila.friend.McFriend;

public record ChiselMode(boolean on) implements CustomPayload {
   public static final CustomPayload.Id<ChiselMode> TYPE = new CustomPayload.Id(McFriend.id("chisel_mode"));
   public static final PacketCodec<PacketByteBuf, ChiselMode> CODEC = CustomPayload.codecOf(ChiselMode::write, ChiselMode::read);

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.method_52964(this.on);
   }

   private static ChiselMode read(PacketByteBuf buf) {
      return new ChiselMode(buf.readBoolean());
   }
}
