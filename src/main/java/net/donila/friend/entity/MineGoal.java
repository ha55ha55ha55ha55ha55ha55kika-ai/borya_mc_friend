package net.donila.friend.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.Goal.Control;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import net.donila.friend.perception.Eyes;

public class MineGoal extends Goal {
   static final double REACH = 3.2;
   private static final int SWING_TICKS = 6;
   private static final int GIVE_UP_TICKS = 100;
   private final FriendEntity friend;
   private BlockPos target;
   private double progress;
   private int walkedTicks;
   private int sinceSwing;

   public MineGoal(FriendEntity friend) {
      this.friend = friend;
      this.setControls(EnumSet.of(Control.field_18405, Control.field_18406));
   }

   public boolean canStart() {
      if (!this.friend.hasPickaxe()) {
         return false;
      } else {
         BlockPos wanted = this.friend.getMiningTarget();
         if (wanted == null) {
            return false;
         } else if (!this.friend.canWalkTo(wanted)) {
            this.friend.forgetMiningTarget(wanted);
            return false;
         } else {
            return true;
         }
      }
   }

   public boolean shouldContinue() {
      if (this.target != null && this.friend.hasPickaxe()) {
         if (!Eyes.isOre(this.friend.getWorld().getBlockState(this.target))) {
            return false;
         } else {
            return this.walkedTicks < 100;
         }
      } else {
         return false;
      }
   }

   public void start() {
      this.target = this.friend.getMiningTarget();
      this.progress = (double)0.0F;
      this.walkedTicks = 0;
      this.sinceSwing = 0;
   }

   public void stop() {
      this.clearCracks();
      if (this.target != null && this.walkedTicks >= 100) {
         this.friend.forgetMiningTarget(this.target);
      }

      this.target = null;
      this.friend.getNavigation().stop();
   }

   public boolean shouldRunEveryTick() {
      return true;
   }

   public void tick() {
      if (this.target != null) {
         Vec3d centre = Vec3d.ofCenter(this.target);
         this.friend.getLookControl().lookAt(centre.x, centre.y, centre.z);
         double distance = this.friend.getEyePos().distanceTo(centre);
         if (distance > 3.2) {
            BlockPos current = this.friend.getMiningTarget();
            if (current != null && !current.equals(this.target)) {
               double toCurrent = this.friend.getEyePos().distanceTo(Vec3d.ofCenter(current));
               if (toCurrent < distance) {
                  this.clearCracks();
                  this.target = current;
                  this.progress = (double)0.0F;
                  this.walkedTicks = 0;
                  this.friend.getNavigation().stop();
                  return;
               }
            }

            ++this.walkedTicks;
            this.progress = (double)0.0F;
            this.clearCracks();
            if (this.friend.getNavigation().isNearPathStartPos()) {
               this.friend.forgetMiningTarget(this.target);
               this.target = null;
            } else {
               if (this.friend.getNavigation().isIdle()) {
                  this.friend.getNavigation().startMovingTo(centre.x, centre.y, centre.z, (double)1.0F);
               }

            }
         } else {
            this.friend.getNavigation().stop();
            BlockState state = this.friend.getWorld().getBlockState(this.target);
            if (++this.sinceSwing >= 6) {
               this.sinceSwing = 0;
               this.friend.swingHand(Hand.field_5808);
               BlockSoundGroup sound = state.getSoundGroup();
               this.friend.getWorld().playSound((PlayerEntity)null, this.target, sound.getHitSound(), SoundCategory.field_15245, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
               this.spitChips(state);
            }

            this.progress += this.stepFor(state);
            this.friend.getWorld().setBlockBreakingInfo(this.friend.getId(), this.target, Math.min(9, (int)(this.progress * (double)10.0F)));
            if (this.progress >= (double)1.0F) {
               this.friend.getWorld().breakBlock(this.target, true, this.friend);
               this.friend.onMined(this.target);
               this.clearCracks();
               this.target = null;
            }

         }
      }
   }

   private double stepFor(BlockState state) {
      float hardness = state.getHardness(this.friend.getWorld(), this.target);
      if (hardness < 0.0F) {
         return (double)0.0F;
      } else if (hardness == 0.0F) {
         return (double)1.0F;
      } else {
         ItemStack tool = this.friend.getEquippedStack(EquipmentSlot.field_6173);
         float speed = tool.getMiningSpeedMultiplier(state);
         boolean right = tool.isSuitableFor(state);
         return (double)(speed / hardness) / (right ? (double)30.0F : (double)100.0F);
      }
   }

   private void spitChips(BlockState state) {
      World var3 = this.friend.getWorld();
      if (var3 instanceof ServerWorld level) {
         Vec3d var7 = Vec3d.ofCenter(this.target);
         Vec3d toFriend = this.friend.getEyePos().subtract(var7);
         Direction face = Direction.getFacing(toFriend.x, toFriend.y, toFriend.z);
         Vec3d spot = var7.add((double)face.getOffsetX() * 0.55, (double)face.getOffsetY() * 0.55, (double)face.getOffsetZ() * 0.55);
         level.spawnParticles(new BlockStateParticleEffect(ParticleTypes.field_11217, state), spot.x, spot.y, spot.z, 6, 0.12, 0.12, 0.12, 0.02);
      }
   }

   private void clearCracks() {
      if (this.target != null) {
         this.friend.getWorld().setBlockBreakingInfo(this.friend.getId(), this.target, -1);
      }

   }

   public static boolean isPickaxe(ItemStack stack) {
      return stack.isIn(ItemTags.field_42614);
   }
}
