package net.donila.friend.debug;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

import net.donila.friend.McFriend;

public record BoxReport(boolean hasA, BlockPos a, boolean hasB, BlockPos b) implements CustomPayload {
   public static final CustomPayload.Id<BoxReport> TYPE = new CustomPayload.Id(McFriend.id("box"));
   public static final PacketCodec<PacketByteBuf, BoxReport> CODEC = CustomPayload.codecOf(BoxReport::write, BoxReport::read);

   public static BoxReport none() {
      return new BoxReport(false, BlockPos.ORIGIN, false, BlockPos.ORIGIN);
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.method_52964(this.hasA);
      buf.writeBlockPos(this.a);
      buf.method_52964(this.hasB);
      buf.writeBlockPos(this.b);
   }

   private static BoxReport read(PacketByteBuf buf) {
      return new BoxReport(buf.readBoolean(), buf.readBlockPos(), buf.readBoolean(), buf.readBlockPos());
   }
}
