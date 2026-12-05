package net.donila.friend.task;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Terrain;

final class Bunker {
   static final int СТАВИТЬ = 4;
   static final int СТАВИТЬ_ВПЛОТНУЮ = 2;
   static final double ВПЛОТНУЮ = (double)3.0F;
   static final int ЖДЁТ_КЛЕТКУ = 20;
   static final int ОТТОЛКНУТЬ_РАЗ = 2;
   static final int ОТТОЛКНУТЬ_КАЖДЫЕ = 12;
   static final double НА_МЕСТЕ = 0.8;
   final BlockPos низ;
   private final List<BlockPos> надо = new ArrayList();
   final List<BlockPos> поставлено = new ArrayList();
   private final List<Direction> стороны = new ArrayList();
   private int верх;
   private long ставитьВ;
   private int ждал;
   private int неНаЗемле;
   int толкнул;
   private long толкнутьВ;

   private Bunker(BlockPos низ) {
      this.низ = низ.toImmutable();
   }

   static Bunker вокруг(BoryaEntity who, ServerWorld мир, MobEntity от) {
      if (!who.isTouchingWater() && !who.isInLava()) {
         BlockPos низ = who.getBlockPos();

         for(int i = 0; i < 3 && пусто(мир, низ.method_10074()); ++i) {
            низ = низ.method_10074();
         }

         if (!пусто(мир, низ.method_10074()) && (низ.equals(who.getBlockPos()) || мир.getFluidState(низ).isEmpty())) {
            Bunker коробка = new Bunker(низ);
            return коробка.расчёт(who, мир, от) && !коробка.надо.isEmpty() && Burrow.блоков(who) >= коробка.надо.size() ? коробка : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static boolean пусто(ServerWorld мир, BlockPos где) {
      return мир.getBlockState(где).getCollisionShape(мир, где).isEmpty();
   }

   private boolean расчёт(BoryaEntity who, ServerWorld мир, MobEntity от) {
      this.надо.clear();
      this.стороны.clear();
      double ноги = who.isOnGround() && this.низ.equals(who.getBlockPos()) ? who.getY() : Terrain.footHeight(мир, this.низ);
      this.верх = MathHelper.floor(ноги + (double)who.getHeight() - 0.001);
      this.стороны.addAll(Type.field_11062.stream().toList());
      if (от != null) {
         double dx = от.getX() - ((double)this.низ.getX() + (double)0.5F);
         double dz = от.getZ() - ((double)this.низ.getZ() + (double)0.5F);
         this.стороны.sort(Comparator.comparingDouble((к) -> -((double)к.getOffsetX() * dx + (double)к.getOffsetZ() * dz)));
      }

      for(Direction сторона : this.стороны) {
         BlockPos рядом = this.низ.method_10093(сторона);

         for(int y = this.низ.getY(); y <= this.верх; ++y) {
            if (!this.учесть(мир, new BlockPos(рядом.getX(), y, рядом.getZ()))) {
               return false;
            }
         }
      }

      return this.учесть(мир, new BlockPos(this.низ.getX(), this.верх + 1, this.низ.getZ()));
   }

   private boolean учесть(ServerWorld мир, BlockPos где) {
      BlockState s = мир.getBlockState(где);
      if (s.isFullCube(мир, где)) {
         return true;
      } else if (!s.isAir() && !s.isReplaceable()) {
         return false;
      } else {
         this.надо.add(где);
         return true;
      }
   }

   boolean ждёт() {
      return this.ждал > 0;
   }

   boolean готов() {
      return this.надо.isEmpty();
   }

   boolean наМесте(BoryaEntity who) {
      double dx = who.getX() - ((double)this.низ.getX() + (double)0.5F);
      double dz = who.getZ() - ((double)this.низ.getZ() + (double)0.5F);
      double dy = who.getY() - (double)this.низ.getY();
      return dx * dx + dz * dz <= 0.6400000000000001 && dy >= (double)-1.5F && dy <= (double)3.5F;
   }

   void держать(BoryaEntity who) {
      Vec3d v = who.getVelocity();
      who.setVelocity((double)0.0F, v.y, (double)0.0F);
      who.refreshPositionAndAngles((double)this.низ.getX() + (double)0.5F, who.getY(), (double)this.низ.getZ() + (double)0.5F, who.getYaw(), who.getPitch());
   }

   boolean строить(BoryaEntity who, ServerWorld мир) {
      long сейчас = мир.getTime();
      this.держать(who);
      if (сейчас < this.ставитьВ) {
         return true;
      } else {
         this.надо.removeIf((гдеx) -> мир.getBlockState(гдеx).isFullCube(мир, гдеx));
         if (this.надо.isEmpty()) {
            return true;
         } else {
            MobEntity злой = who.враги().нацелился(who);
            BlockPos куда = null;
            double ближе = Double.MAX_VALUE;

            for(BlockPos где : this.надо) {
               if (!занята(who, мир, где)) {
                  boolean крыша = где.getX() == this.низ.getX() && где.getZ() == this.низ.getZ();
                  double даль = злой != null && !крыша ? злой.squaredDistanceTo(Vec3d.ofCenter(где)) : 8.988465674311579E307;
                  if (куда == null || даль < ближе) {
                     куда = где;
                     ближе = даль;
                  }
               }
            }

            if (куда == null) {
               this.оттолкнуть(who, мир, сейчас);
               return ++this.ждал < 20;
            } else if (!who.isOnGround() && куда.getX() == this.низ.getX() && куда.getZ() == this.низ.getZ() && this.неНаЗемле++ < 20) {
               return true;
            } else {
               this.ждал = 0;
               if (!Burrow.поставить(who, мир, куда)) {
                  return false;
               } else {
                  this.надо.remove(куда);
                  this.поставлено.add(куда);
                  this.ставитьВ = сейчас + (long)(who.враги().рядом(who, (double)3.0F) ? 2 : 4);
                  return true;
               }
            }
         }
      }
   }

   private void оттолкнуть(BoryaEntity who, ServerWorld мир, long сейчас) {
      if (this.толкнул < 2 && сейчас >= this.толкнутьВ) {
         for(BlockPos где : this.надо) {
            Iterator var7 = мир.getEntitiesByClass(MobEntity.class, new Box(где), (кто) -> кто.isAlive() && Enemies.злой(кто)).iterator();
            if (var7.hasNext()) {
               MobEntity злой = (MobEntity)var7.next();
               ++this.толкнул;
               this.толкнутьВ = сейчас + 12L;
               оттолкнуть(who, злой);
               return;
            }
         }

      }
   }

   static void оттолкнуть(BoryaEntity who, MobEntity злой) {
      who.swingHand(Hand.field_5808);
      who.playSound(SoundEvents.field_14625, 1.0F, 1.0F);
      Gaze.глазами(who, (Entity)злой);
      злой.damage(who.getDamageSources().mobAttack(who), 2.0F);
      McFriend.LOGGER.info("Боря: {} мешает спрятаться — ударил, чтобы отлетел", злой.getType().getName().getString());
   }

   private static boolean занята(BoryaEntity who, ServerWorld мир, BlockPos где) {
      return !мир.getEntitiesByClass(LivingEntity.class, new Box(где), (кто) -> кто.isAlive() && !кто.isSpectator()).isEmpty();
   }

   List<BlockPos> чтоЛомать(BoryaEntity who, ServerWorld мир) {
      List<BlockPos> выход = new ArrayList();

      for(int i = this.стороны.size() - 1; i >= 0 && выход.isEmpty(); --i) {
         BlockPos рядом = this.низ.method_10093((Direction)this.стороны.get(i));
         List<BlockPos> сторона = new ArrayList();

         for(int y = this.верх; y >= this.низ.getY(); --y) {
            сторона.add(new BlockPos(рядом.getX(), y, рядом.getZ()));
         }

         if (this.поставлено.containsAll(сторона)) {
            выход.addAll(сторона);
         }
      }

      List<BlockPos> что = new ArrayList(выход);

      for(BlockPos где : this.поставлено) {
         BlockState s = мир.getBlockState(где);
         if (!что.contains(где) && Breaking.ticks(мир, где, s, (ItemStack)Burrow.лучшийДля(who, s)) <= (double)60.0F) {
            что.add(где);
         }
      }

      return (List<BlockPos>)(что.isEmpty() ? new ArrayList(this.поставлено) : что);
   }
}
