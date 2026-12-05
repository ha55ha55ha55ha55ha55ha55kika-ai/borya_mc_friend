package net.donila.friend.task;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class УчитсяКопать implements Task {
   static final int RANK = 12;
   static final int СМОТРЕТЬ = 15;
   static final int ДОЛЬШЕ = 600;
   private Шаг шаг;
   private PlayerEntity ты;
   private int с;
   private boolean кончил;
   private boolean научился;
   private boolean окно;
   private Vec3d рука;
   public static volatile int эффектов;

   public УчитсяКопать() {
      this.шаг = УчитсяКопать.Шаг.ДОСТАЁТ;
   }

   public String name() {
      return "учится копать";
   }

   public String doing() {
      return this.шаг == УчитсяКопать.Шаг.ДОСТАЁТ ? "достаёт кирку хозяйки" : "научился копать";
   }

   public int rank() {
      return 12;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         if (Кирка.пораУчиться()) {
            World var3 = who.getWorld();
            if (var3 instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)var3;
               PlayerEntity var4 = Кирка.ты(мир, who, (double)20.0F);
               return Кирка.вместе(мир, who, var4) && ПодЗемлёй.свободен(who) && !who.bubble().говорит() && who.isOnGround() && !who.isTouchingWater();
            }
         }

         return false;
      }
   }

   public void begin(BoryaEntity who) {
      this.шаг = УчитсяКопать.Шаг.ДОСТАЁТ;
      this.с = who.age;
      this.кончил = false;
      this.научился = false;
      this.окно = false;
      World var3 = who.getWorld();
      PlayerEntity var10001;
      if (var3 instanceof ServerWorld мир) {
         var10001 = Кирка.ты(мир, who, (double)28.0F);
      } else {
         var10001 = null;
      }

      this.ты = var10001;
      who.stop();
      ItemStack кирка = найтиКирку(who);
      if (!кирка.isEmpty()) {
         ItemStack вПравой = who.getMainHandStack();
         if (!вПравой.isEmpty()) {
            Inventory var5 = who.bag();
            if (var5 instanceof SimpleInventory) {
               SimpleInventory мешок = (SimpleInventory)var5;
               ItemStack не = мешок.addStack(вПравой.copy());
               who.setStackInHand(Hand.field_5808, не.isEmpty() ? ItemStack.EMPTY : не);
            }
         }

         who.equipStack(EquipmentSlot.field_6171, кирка.copyWithCount(1));
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
         who.показывать(true);
      }

      this.рука = гдеРука(who);
      who.eyes().смотреть(this.рука, false);
      McFriend.LOGGER.info("Боря: учёба кирке — достаю кирку {}", кирка.isEmpty() ? "(кирки нет)" : кирка.getName().getString());
   }

   static ItemStack найтиКирку(BoryaEntity who) {
      ItemStack люба = ItemStack.EMPTY;
      if (КиркаХозяйки.она(who.getMainHandStack())) {
         return who.getMainHandStack();
      } else {
         if (who.getMainHandStack().getItem() instanceof PickaxeItem) {
            люба = who.getMainHandStack();
         }

         for(int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (КиркаХозяйки.она(s)) {
               return s;
            }

            if (люба.isEmpty() && s.getItem() instanceof PickaxeItem) {
               люба = s;
            }
         }

         return люба;
      }
   }

   static Vec3d гдеРука(BoryaEntity who) {
      float угол = who.bodyYaw * ((float)Math.PI / 180F);
      double вперёд = 0.55;
      double влево = 0.3;
      return new Vec3d(who.getX() - (double)MathHelper.sin(угол) * вперёд + (double)MathHelper.cos(угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos(угол) * вперёд + (double)MathHelper.sin(угол) * влево);
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил) {
         if (who.age - this.с > 600) {
            this.кончил = true;
         } else {
            who.eyes().смотреть(this.рука, false);
            if (this.шаг == УчитсяКопать.Шаг.ДОСТАЁТ) {
               if (who.age - this.с >= 15) {
                  this.научиться(who);
               }

            } else {
               if (!who.bubble().моя(this)) {
                  this.открытьОкно(who);
                  this.кончил = true;
               }

            }
         }
      }
   }

   private void научиться(BoryaEntity who) {
      this.шаг = УчитсяКопать.Шаг.ГОВОРИТ;
      if (!Кирка.умеет()) {
         if (MineProgress.показСтенки() == null || MineProgress.показУзлы() == null) {
            MineProgress.показать(List.of(), List.of("к1"));
         }

         MineProgress.плюсУровень();
         PlayerEntity var3 = this.ты;
         if (var3 instanceof ServerPlayerEntity) {
            ServerPlayerEntity игрок = (ServerPlayerEntity)var3;
            if (ServerPlayNetworking.canSend(игрок, ОкноШахты.TYPE)) {
               MineProgress.ждатьПервоеКопание();
            }
         }
      }

      this.научился = true;
      World var5 = who.getWorld();
      if (var5 instanceof ServerWorld мир) {
         мир.spawnParticles(ParticleTypes.field_11211, who.getX(), who.getY() + (double)1.0F, who.getZ(), 40, (double)0.5F, 0.9, (double)0.5F, 0.05);
      }

      who.показалУровень();
      if (this.ты != null) {
         this.ты.sendMessage(Text.translatable("mcfriend.mine.level", new Object[]{MineProgress.уровень()}), true);
         this.ты.playSoundToPlayer(SoundEvents.field_26980, SoundCategory.field_15248, 1.0F, 1.0F);
         this.ты.playSoundToPlayer((SoundEvent)SoundEvents.field_14793.comp_349(), SoundCategory.field_15248, 0.8F, 1.0F);
         this.ты.sendMessage(Text.translatable("mcfriend.mine.learned").formatted(Formatting.field_1060), false);
      }

      ++эффектов;
      McFriend.LOGGER.info("Боря: учёба кирке — как новый уровень: искры, звук, строка «уровень шахты {}», зелёная надпись", MineProgress.уровень());
      McFriend.LOGGER.info("Боря: учёба кирке — научился копать: «Деревянная кирка» открыта, уровень шахты {}, вместе {} мин, руды {}", new Object[]{MineProgress.уровень(), MineProgress.вместеВШахте() / 1200L, MineProgress.рудыУчёбы()});
      if (!Remark.сказать(who, Lines.ШАХТА_НАУЧИЛСЯ, this)) {
         this.открытьОкно(who);
         this.кончил = true;
      }

   }

   private void открытьОкно(BoryaEntity who) {
      if (!this.окно) {
         this.окно = true;
         who.кирка().окноЖдёт = false;
         послатьОкно(this.ты);
      }
   }

   static void послатьОкно(PlayerEntity ты) {
      if (ты instanceof ServerPlayerEntity игрок) {
         if (ServerPlayNetworking.canSend(игрок, ОкноШахты.TYPE)) {
            ServerPlayNetworking.send(игрок, new ОкноШахты());
            McFriend.LOGGER.info("Боря: учёба кирке — окно шахты у тебя");
         }
      }

   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   public void end(BoryaEntity who) {
      who.показывать(false);
      Получил.убратьИзРуки(who);
      who.инструментДля(Blocks.field_10418.getDefaultState());
      Gaze.отпустить(who, this.рука);
      if (this.научился && !this.окно) {
         who.кирка().окноЖдёт = true;
      }

      this.ты = null;
      this.рука = null;
   }

   private static enum Шаг {
      ДОСТАЁТ,
      ГОВОРИТ;

      // $FF: synthetic method
      private static Шаг[] $values() {
         return new Шаг[]{ДОСТАЁТ, ГОВОРИТ};
      }
   }
}
