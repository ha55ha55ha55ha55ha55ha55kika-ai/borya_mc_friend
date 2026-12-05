package net.donila.friend.okno;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;

public record ОкноБориСостояние(int боря, int x, int y, int z, float здоровье, float здоровьеИз, float сытость, float сытостьИз, float силы, float силыИз, String дело, ItemStack значок, int значокОсобый, ItemStack вРуке, ItemStack вЛевой, float солнце, float дождь, float гроза, float блоки, int вещи) implements CustomPayload {
   public static final CustomPayload.Id<ОкноБориСостояние> TYPE = new CustomPayload.Id(McFriend.id("borya_window_state"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориСостояние> CODEC = PacketCodec.ofStatic(ОкноБориСостояние::записать, ОкноБориСостояние::прочитать);

   public static ОкноБориСостояние из(BoryaEntity б) {
      Meter сыт = б.meters().get("сытость");
      Meter сил = б.meters().get("энергия");
      ДелоСтрокой.Дело дело = ДелоСтрокой.из(б);
      return new ОкноБориСостояние(б.getId(), б.getBlockX(), б.getBlockY(), б.getBlockZ(), б.getHealth(), б.getMaxHealth(), сыт == null ? 0.0F : (float)сыт.value(), сыт == null ? 0.0F : (float)сыт.max(), сил == null ? 0.0F : (float)сил.value(), сил == null ? 0.0F : (float)сил.max(), дело.строка(), дело.значок(), дело.особый(), б.getMainHandStack().copy(), б.getOffHandStack().copy(), б.getWorld().getDimension().getSkyAngle(б.getWorld().getTimeOfDay()), б.getWorld().getRainGradient(1.0F), б.getWorld().getThunderGradient(1.0F), б.запасБлоков().доляВОкне(б), б.запасДерева().вещиВОкне() | б.запасЖелеза().вОкне());
   }

   private static void записать(RegistryByteBuf buf, ОкноБориСостояние с) {
      buf.writeVarInt(с.боря);
      buf.writeVarInt(с.x);
      buf.writeVarInt(с.y);
      buf.writeVarInt(с.z);
      buf.method_52941(с.здоровье);
      buf.method_52941(с.здоровьеИз);
      buf.method_52941(с.сытость);
      buf.method_52941(с.сытостьИз);
      buf.method_52941(с.силы);
      buf.method_52941(с.силыИз);
      buf.writeString(с.дело);
      ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.значок);
      buf.method_52997(с.значокОсобый);
      ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.вРуке);
      ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.вЛевой);
      buf.method_52941(с.солнце);
      buf.method_52941(с.дождь);
      buf.method_52941(с.гроза);
      buf.method_52941(с.блоки);
      buf.writeVarInt(с.вещи);
   }

   private static ОкноБориСостояние прочитать(RegistryByteBuf buf) {
      return new ОкноБориСостояние(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readString(), (ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf), buf.readByte(), (ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf), (ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt());
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }
}
