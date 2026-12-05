package net.donila.friend.task;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

public final class ПослеСна implements Task {
   static final int RANK = 12;
   static final double БЛИЖЕ = (double)3.0F;
   static final int ПЕШКОМ = 300;
   static final long ЖИВЁТ = 2400L;
   static final double ЗА_СПИНОЙ = (double)6.0F;
   private PlayerEntity ты;
   private int с;
   private final Посылка посылка = new Посылка();
   private int trip = -1;
   private boolean кончил;
   private boolean вРуке;

   public String name() {
      return "после сна в шахте";
   }

   public String doing() {
      return "несёт тебе кровать";
   }

   public int rank() {
      return 12;
   }

   public boolean claims(BoryaEntity who) {
      if (who.tasks().current() == this) {
         return !this.кончил;
      } else {
         if (!who.isSleeping() && !who.вОбмороке()) {
            World var3 = who.getWorld();
            if (var3 instanceof ServerWorld) {
               ServerWorld мир = (ServerWorld)var3;
               Кирка к = who.кирка();
               boolean проснулся = к.проснулсяВ >= 0L && мир.getTime() - к.проснулсяВ <= 2400L;
               if (!проснулся && к.проснулсяВ >= 0L) {
                  к.проснулсяВ = -1L;
               }

               return (к.несётКровать && естьКровать(who) || проснулся) && Кирка.ты(мир, who, (double)512.0F) != null;
            }
         }

         return false;
      }
   }

   public void begin(BoryaEntity who) {
      this.кончил = false;
      this.с = who.age;
      this.посылка.сброс();
      this.trip = -1;
      this.вРуке = false;
      World var3 = who.getWorld();
      if (!(var3 instanceof ServerWorld мир)) {
         this.кончил = true;
      } else {
         Кирка var4 = who.кирка();
         this.ты = Кирка.ты(мир, who, (double)512.0F);
         if (!var4.несётКровать) {
            var4.проснулсяВ = -1L;
            if (var4.тыБылТут || this.ты == null) {
               if (this.ты != null) {
                  Remark.сказать(who, Lines.СОН_ТЫ_ТУТ, (Object)null);
               }

               McFriend.LOGGER.info("Боря: сон в шахте — проснулся, ты рядом: кровать оставил");
               this.кончил = true;
               return;
            }

            if (!this.снять(who, мир, var4.кроватьПослеСна)) {
               McFriend.LOGGER.info("Боря: сон в шахте — проснулся, тебя нет, а кровати уже нет: иду к тебе");
               this.кончил = true;
               return;
            }

            var4.несётКровать = true;
         }

         this.показать(who);
         McFriend.LOGGER.info("Боря: сон в шахте — несу тебе кровать, ты в {} бл", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.ты)));
         if ((double)who.distanceTo(this.ты) > (double)60.0F) {
            this.перенестись(who);
         }

      }
   }

   static boolean естьКровать(BoryaEntity who) {
      for(int i = 0; i < who.bag().size(); ++i) {
         if (who.bag().getStack(i).getItem() instanceof BedItem) {
            return true;
         }
      }

      return false;
   }

   static BlockPos изголовье(BlockPos где, BlockState s) {
      return s.get(BedBlock.PART) == BedPart.field_12560 ? где.toImmutable() : где.method_10093((Direction)s.get(BedBlock.FACING)).toImmutable();
   }

   private boolean снять(BoryaEntity who, ServerWorld мир, BlockPos где) {
      if (где != null && мир.getBlockState(где).getBlock() instanceof BedBlock) {
         BlockState s = мир.getBlockState(где);
         BlockPos голова = изголовье(где, s);
         BlockState г = мир.getBlockState(голова);
         if (г.getBlock() instanceof BedBlock && !голова.equals(who.кровать().где())) {
            ItemStack кровать = new ItemStack(г.getBlock());
            Inventory var9 = who.bag();
            if (var9 instanceof SimpleInventory) {
               SimpleInventory мешок = (SimpleInventory)var9;
               if (мешок.canInsert(кровать)) {
                  BlockPos ноги = голова.method_10093(((Direction)г.get(BedBlock.FACING)).getOpposite());
                  BlockState н = мир.getBlockState(ноги);
                  who.swingHand(Hand.field_5808);
                  мир.breakBlock(голова, false, who);
                  if (н.getBlock() instanceof BedBlock) {
                     мир.syncWorldEvent(2001, ноги, Block.getRawIdFromState(н));
                     if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
                        мир.removeBlock(ноги, false);
                     }
                  }

                  мешок.addStack(кровать);
                  McFriend.LOGGER.info("Боря: сон в шахте — снял кровать {}, несу тебе", голова.toShortString());
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void показать(BoryaEntity who) {
      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (s.getItem() instanceof BedItem) {
            who.equipStack(EquipmentSlot.field_6171, s.copyWithCount(1));
            who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.0F);
            this.вРуке = true;
            return;
         }
      }

   }

   private void убрать(BoryaEntity who) {
      if (this.вРуке && who.getOffHandStack().getItem() instanceof BedItem) {
         who.equipStack(EquipmentSlot.field_6171, ItemStack.EMPTY);
         who.setEquipmentDropChance(EquipmentSlot.field_6171, 0.085F);
      }

      this.вРуке = false;
   }

   public void tick(BoryaEntity who) {
      if (!this.кончил && this.ты != null) {
         if (!this.ты.isAlive()) {
            this.кончил = true;
         } else if ((double)who.distanceTo(this.ты) <= (double)3.0F) {
            who.stop();
            Gaze.at(who, this.ты.getEyePos());
            Remark.сказать(who, Lines.СОН_ТЫ_НЕДАЛЕКО, (Object)null);
            this.кинуть(who);
         } else if (who.age - this.с <= 300 && !((double)who.distanceTo(this.ты) > (double)60.0F) || !this.перенестись(who)) {
            if (this.посылка.пора(who, this.ты.getPos(), (double)2.0F)) {
               BlockPos к = Spots.near(who.getWorld(), Spots.of(who.getWorld()), this.ты.getBlockPos(), 1, 2, 2, 2, who.getBlockPos(), (double)who.getHeight());
               this.посылка.кТебе(who, к != null ? к : this.ты.getBlockPos(), this.ты.getPos(), (double)2.0F);
               this.trip = who.trip();
            }

         }
      }
   }

   private boolean перенестись(BoryaEntity who) {
      if (!Teleport.заСпину(who, this.ты, (double)6.0F) && !Teleport.поближе(who, this.ты)) {
         return false;
      } else {
         Gaze.at(who, this.ты.getEyePos());
         Remark.сказать(who, Lines.СОН_ОДИН_ДАЛЕКО, (Object)null);
         this.кинуть(who);
         McFriend.LOGGER.info("Боря: сон в шахте — проснулся один, ты далеко: перенёсся к тебе с кроватью");
         return true;
      }
   }

   private void кинуть(BoryaEntity who) {
      this.убрать(who);

      for(int i = 0; i < who.bag().size(); ++i) {
         ItemStack s = who.bag().getStack(i);
         if (s.getItem() instanceof BedItem) {
            ItemStack одна = s.split(1);
            who.bag().setStack(i, s.isEmpty() ? ItemStack.EMPTY : s);
            ItemEntity лежит = Toss.подНоги(who, одна, this.ты.getPos());
            McFriend.LOGGER.info("Боря: сон в шахте — кинул тебе кровать {}", лежит == null ? "(не вышло)" : лежит.getBlockPos().toShortString());
            break;
         }
      }

      who.кирка().несётКровать = false;
      this.кончил = true;
   }

   public boolean done(BoryaEntity who) {
      return this.кончил;
   }

   public void end(BoryaEntity who) {
      if (this.trip >= 0 && who.trip() == this.trip) {
         who.stop();
      }

      this.убрать(who);
      Gaze.отпустить(who, this.ты != null ? this.ты.getEyePos() : null);
      this.ты = null;
      this.trip = -1;
   }
}
