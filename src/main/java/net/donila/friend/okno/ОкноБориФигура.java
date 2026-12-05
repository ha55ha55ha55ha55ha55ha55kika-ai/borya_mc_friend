package net.donila.friend.okno;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.data.DataTracker.SerializedEntry;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mixin.SynchedEntityDataAccess;

public record ОкноБориФигура(int боря, double x, double y, double z, int тик, List<DataTracker.SerializedEntry<?>> числа, List<ItemStack> вещи, float замах, boolean правой, int боль, int смерть, float плавает, boolean вВоде, int тянет, int кровать, float поворот, float наклон, float тело, float голова) implements CustomPayload {
   public static final CustomPayload.Id<ОкноБориФигура> TYPE = new CustomPayload.Id(McFriend.id("borya_window_figure"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориФигура> CODEC = PacketCodec.ofStatic(ОкноБориФигура::записать, ОкноБориФигура::прочитать);
   public static final List<EquipmentSlot> МЕСТА;
   private static final int КОНЕЦ = 255;

   public static ОкноБориФигура из(BoryaEntity б) {
      List<DataTracker.SerializedEntry<?>> числа = new ArrayList();

      for(DataTracker.Entry<?> ч : ((SynchedEntityDataAccess)б.getDataTracker()).mcfriend$все()) {
         if (ч != null) {
            числа.add(ч.toSerialized());
         }
      }

      List<ItemStack> вещи = new ArrayList(МЕСТА.size());

      for(EquipmentSlot место : МЕСТА) {
         вещи.add(б.getEquippedStack(место).copy());
      }

      Direction кровать = б.getSleepingDirection();
      return new ОкноБориФигура(б.getId(), б.getX(), б.getY(), б.getZ(), б.age, числа, вещи, б.handSwingProgress, б.preferredHand != Hand.field_5810, б.hurtTime, б.deathTime, б.getLeaningPitch(1.0F), б.isTouchingWater(), б.getItemUseTimeLeft(), кровать == null ? -1 : кровать.getHorizontal(), б.getYaw(), б.getPitch(), б.bodyYaw, б.headYaw);
   }

   private static void записать(RegistryByteBuf buf, ОкноБориФигура ф) {
      buf.writeVarInt(ф.боря);
      buf.method_52940(ф.x);
      buf.method_52940(ф.y);
      buf.method_52940(ф.z);
      buf.writeVarInt(ф.тик);

      for(DataTracker.SerializedEntry<?> ч : ф.числа) {
         ч.write(buf);
      }

      buf.method_52997(255);

      for(ItemStack вещь : ф.вещи) {
         ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, вещь);
      }

      buf.method_52941(ф.замах);
      buf.method_52964(ф.правой);
      buf.writeVarInt(ф.боль);
      buf.writeVarInt(ф.смерть);
      buf.method_52941(ф.плавает);
      buf.method_52964(ф.вВоде);
      buf.writeVarInt(ф.тянет);
      buf.method_52997(ф.кровать + 1);
      buf.method_52941(ф.поворот);
      buf.method_52941(ф.наклон);
      buf.method_52941(ф.тело);
      buf.method_52941(ф.голова);
   }

   private static ОкноБориФигура прочитать(RegistryByteBuf buf) {
      int боря = buf.readVarInt();
      double x = buf.readDouble();
      double y = buf.readDouble();
      double z = buf.readDouble();
      int тик = buf.readVarInt();
      List<DataTracker.SerializedEntry<?>> числа = new ArrayList();

      for(int номер = buf.readUnsignedByte(); номер != 255; номер = buf.readUnsignedByte()) {
         числа.add(SerializedEntry.fromBuf(buf, номер));
      }

      List<ItemStack> вещи = new ArrayList(МЕСТА.size());

      for(int i = 0; i < МЕСТА.size(); ++i) {
         вещи.add((ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
      }

      float замах = buf.readFloat();
      boolean правой = buf.readBoolean();
      int боль = buf.readVarInt();
      int смерть = buf.readVarInt();
      float плавает = buf.readFloat();
      boolean вВоде = buf.readBoolean();
      int тянет = buf.readVarInt();
      int кровать = buf.readByte() - 1;
      float поворот = buf.readFloat();
      float наклон = buf.readFloat();
      float тело = buf.readFloat();
      float голова = buf.readFloat();
      return new ОкноБориФигура(боря, x, y, z, тик, числа, вещи, замах, правой, боль, смерть, плавает, вВоде, тянет, кровать, поворот, наклон, тело, голова);
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   static {
      МЕСТА = List.of(EquipmentSlot.field_6173, EquipmentSlot.field_6171, EquipmentSlot.field_6166, EquipmentSlot.field_6172, EquipmentSlot.field_6174, EquipmentSlot.field_6169);
   }
}
