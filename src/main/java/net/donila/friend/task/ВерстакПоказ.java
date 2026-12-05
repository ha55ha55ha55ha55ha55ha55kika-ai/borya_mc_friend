package net.donila.friend.task;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import net.donila.friend.McFriend;

public record ВерстакПоказ(boolean on, boolean печка) implements CustomPayload {
   public static final CustomPayload.Id<ВерстакПоказ> TYPE = new CustomPayload.Id(McFriend.id("table_show"));
   public static final PacketCodec<PacketByteBuf, ВерстакПоказ> CODEC = CustomPayload.codecOf(ВерстакПоказ::write, ВерстакПоказ::read);

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.method_52964(this.on);
      buf.method_52964(this.печка);
   }

   private static ВерстакПоказ read(PacketByteBuf buf) {
      return new ВерстакПоказ(buf.readBoolean(), buf.readBoolean());
   }
}
