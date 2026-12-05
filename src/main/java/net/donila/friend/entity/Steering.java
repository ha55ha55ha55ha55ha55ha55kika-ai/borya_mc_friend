package net.donila.friend.entity;

import net.minecraft.entity.ai.control.JumpControl;
import net.minecraft.entity.ai.control.MoveControl.State;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;


final class Steering extends MoveControl {
   private boolean свойХод;

   Steering(MobEntity mob) {
      super(mob);
   }

   void ходом(float вперёд, float вбок, double скорость) {
      this.forwardMovement = вперёд;
      this.sidewaysMovement = вбок;
      this.speed = скорость;
      this.state = State.field_6376;
      this.свойХод = true;
   }

   public void moveTo(double x, double y, double z, double speed) {
      super.moveTo(x, y, z, speed);
      if (this.afloat()) {
         this.state = State.field_6378;
      }

   }

   public void tick() {
      if (this.state == State.field_6379 && this.afloat()) {
         this.state = State.field_6377;
      }

      JumpControl var3 = this.entity.getJumpControl();
      Hop var10000;
      if (var3 instanceof Hop own) {
         var10000 = own;
      } else {
         var10000 = null;
      }

      Hop hop = var10000;
      boolean ours = hop != null && hop.pressed();
      boolean moving = this.state == State.field_6378;
      boolean вбок = this.state == State.field_6376;
      if (вбок && this.свойХод) {
         this.entity.setMovementSpeed((float)(this.speed * this.entity.getAttributeValue(EntityAttributes.field_23719)));
         this.entity.setForwardSpeed(this.forwardMovement);
         this.entity.setSidewaysSpeed(this.sidewaysMovement);
         this.state = State.field_6377;
      } else {
         super.tick();
      }

      this.свойХод = false;
      if (!вбок) {
         this.entity.setSidewaysSpeed(0.0F);
      }

      if (hop != null && moving && !ours && this.state == State.field_6379 && Hop.needless(this.entity, this.targetY)) {
         hop.release();
         this.state = State.field_6378;
      }

   }

   private boolean afloat() {
      return this.entity.isTouchingWater() || this.entity.isInLava() || this.entity.isClimbing();
   }
}
