package net.donila.friend.okno;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker.SerializedEntry;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mixin.SynchedEntityDataAccess;

public record ОкноБориСущества(List<Существо> кто) implements CustomPayload {
   public static final CustomPayload.Id<ОкноБориСущества> TYPE = new CustomPayload.Id(McFriend.id("borya_window_beings"));
   public static final PacketCodec<RegistryByteBuf, ОкноБориСущества> CODEC = PacketCodec.ofStatic(ОкноБориСущества::записать, ОкноБориСущества::прочитать);
   public static final double ВОКРУГ = (double)30.0F;
   public static final int НЕ_БОЛЬШЕ = 48;
   private static final int КОНЕЦ = 255;

   public static ОкноБориСущества из(BoryaEntity боря) {
      Box где = боря.getBoundingBox().expand((double)30.0F);
      List<Entity> рядом = боря.getWorld().getOtherEntities(боря, где, (ex) -> !ex.isRemoved() && !ex.isSpectator() && ex.getType() != EntityType.field_33456 && ex.getType() != EntityType.field_42623 && ex.getType() != EntityType.field_6083 && МирВокругБори.видноБоре(боря, ex.getX(), ex.getY() + 0.1, ex.getZ()));
      Comparator var10001 = Comparator.comparingInt((ex) -> ex instanceof LivingEntity ? 0 : 1);
      Objects.requireNonNull(боря);
      рядом.sort(var10001.thenComparingDouble(боря::squaredDistanceTo));
      List<Существо> кто = new ArrayList();

      for(Entity e : рядом.subList(0, Math.min(48, рядом.size()))) {
         кто.add(снять(e));
      }

      return new ОкноБориСущества(кто);
   }

   static Существо снять(Entity e) {
      if (e instanceof LivingEntity живое) {
         return снятьЖивое(живое);
      } else {
         List<DataTracker.SerializedEntry<?>> числа = new ArrayList();

         for(DataTracker.Entry<?> ч : ((SynchedEntityDataAccess)e.getDataTracker()).mcfriend$все()) {
            if (ч != null) {
               числа.add(ч.toSerialized());
            }
         }

         List<ItemStack> пусто = new ArrayList(ОкноБориФигура.МЕСТА.size());

         for(int i = 0; i < ОкноБориФигура.МЕСТА.size(); ++i) {
            пусто.add(ItemStack.EMPTY);
         }

         return new Существо(e.getId(), Registries.ENTITY_TYPE.getId(e.getType()), e.getX(), e.getY(), e.getZ(), e.getYaw(), e.getPitch(), e.getYaw(), e.getYaw(), e.age, числа, пусто, 0.0F, true, 0, 0, (GameProfile)null, особое(e));
      }
   }

   static int особое(Entity e) {
      if (e instanceof FallingBlockEntity падает) {
         return Block.getRawIdFromState(падает.getBlockState());
      } else if (e instanceof AbstractDecorationEntity висит) {
         return висит.getHorizontalFacing().getId();
      } else if (e instanceof ExperienceOrbEntity шарик) {
         return шарик.getExperienceAmount();
      } else {
         return 0;
      }
   }

   static Существо снятьЖивое(LivingEntity e) {
      List<DataTracker.SerializedEntry<?>> числа = new ArrayList();

      for(DataTracker.Entry<?> ч : ((SynchedEntityDataAccess)e.getDataTracker()).mcfriend$все()) {
         if (ч != null) {
            числа.add(ч.toSerialized());
         }
      }

      List<ItemStack> вещи = new ArrayList(ОкноБориФигура.МЕСТА.size());

      for(EquipmentSlot место : ОкноБориФигура.МЕСТА) {
         вещи.add(e.getEquippedStack(место).copy());
      }

      Существо var10000 = new Существо;
      int var10002 = e.getId();
      Identifier var10003 = Registries.ENTITY_TYPE.getId(e.getType());
      double var10004 = e.getX();
      double var10005 = e.getY();
      double var10006 = e.getZ();
      float var10007 = e.getYaw();
      float var10008 = e.getPitch();
      float var10009 = e.bodyYaw;
      float var10010 = e.headYaw;
      int var10011 = e.age;
      float var10014 = e.handSwingProgress;
      boolean var10015 = e.preferredHand != Hand.field_5810;
      int var10016 = e.hurtTime;
      int var10017 = e.deathTime;
      GameProfile var10018;
      if (e instanceof PlayerEntity игрок) {
         var10018 = игрок.getGameProfile();
      } else {
         var10018 = null;
      }

      var10000.<init>(var10002, var10003, var10004, var10005, var10006, var10007, var10008, var10009, var10010, var10011, числа, вещи, var10014, var10015, var10016, var10017, var10018, 0);
      return var10000;
   }

   private static void записать(RegistryByteBuf buf, ОкноБориСущества с) {
      buf.writeVarInt(с.кто.size());

      for(Существо к : с.кто) {
         buf.writeVarInt(к.номер);
         buf.writeIdentifier(к.вид);
         buf.method_52940(к.x);
         buf.method_52940(к.y);
         buf.method_52940(к.z);
         buf.method_52941(к.поворот);
         buf.method_52941(к.наклон);
         buf.method_52941(к.тело);
         buf.method_52941(к.голова);
         buf.writeVarInt(к.тик);

         for(DataTracker.SerializedEntry<?> ч : к.числа) {
            ч.write(buf);
         }

         buf.method_52997(255);

         for(ItemStack вещь : к.вещи) {
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, вещь);
         }

         buf.method_52941(к.замах);
         buf.method_52964(к.правой);
         buf.writeVarInt(к.боль);
         buf.writeVarInt(к.смерть);
         buf.method_52964(к.профиль != null);
         if (к.профиль != null) {
            PacketCodecs.GAME_PROFILE.encode(buf, к.профиль);
         }

         buf.writeVarInt(к.особое);
      }

   }

   private static ОкноБориСущества прочитать(RegistryByteBuf buf) {
      int сколько = buf.readVarInt();
      List<Существо> кто = new ArrayList(сколько);

      for(int n = 0; n < сколько; ++n) {
         int номер = buf.readVarInt();
         Identifier вид = buf.readIdentifier();
         double x = buf.readDouble();
         double y = buf.readDouble();
         double z = buf.readDouble();
         float поворот = buf.readFloat();
         float наклон = buf.readFloat();
         float тело = buf.readFloat();
         float голова = buf.readFloat();
         int тик = buf.readVarInt();
         List<DataTracker.SerializedEntry<?>> числа = new ArrayList();

         for(int номерЧисла = buf.readUnsignedByte(); номерЧисла != 255; номерЧисла = buf.readUnsignedByte()) {
            числа.add(SerializedEntry.fromBuf(buf, номерЧисла));
         }

         List<ItemStack> вещи = new ArrayList(ОкноБориФигура.МЕСТА.size());

         for(int i = 0; i < ОкноБориФигура.МЕСТА.size(); ++i) {
            вещи.add((ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
         }

         float замах = buf.readFloat();
         boolean правой = buf.readBoolean();
         int боль = buf.readVarInt();
         int смерть = buf.readVarInt();
         GameProfile профиль = buf.readBoolean() ? (GameProfile)PacketCodecs.GAME_PROFILE.decode(buf) : null;
         int особое = buf.readVarInt();
         кто.add(new Существо(номер, вид, x, y, z, поворот, наклон, тело, голова, тик, числа, вещи, замах, правой, боль, смерть, профиль, особое));
      }

      return new ОкноБориСущества(кто);
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   public static record Существо(int номер, Identifier вид, double x, double y, double z, float поворот, float наклон, float тело, float голова, int тик, List<DataTracker.SerializedEntry<?>> числа, List<ItemStack> вещи, float замах, boolean правой, int боль, int смерть, GameProfile профиль, int особое) {
   }
}
