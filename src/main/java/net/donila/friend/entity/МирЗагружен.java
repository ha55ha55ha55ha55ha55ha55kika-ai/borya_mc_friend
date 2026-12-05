package net.donila.friend.entity;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import net.donila.friend.McFriend;

public record МирЗагружен() implements CustomPayload {
   public static final CustomPayload.Id<МирЗагружен> TYPE = new CustomPayload.Id(McFriend.id("world_loaded"));
   public static final PacketCodec<PacketByteBuf, МирЗагружен> CODEC = CustomPayload.codecOf(МирЗагружен::write, МирЗагружен::read);

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
   }

   private static МирЗагружен read(PacketByteBuf buf) {
      return new МирЗагружен();
   }
}
