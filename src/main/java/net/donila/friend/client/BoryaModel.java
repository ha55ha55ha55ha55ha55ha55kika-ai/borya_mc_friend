package net.donila.friend.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class BoryaModel extends PlayerEntityModel<WalkerEntity> {
   private static final float РУКА_ВПЕРЁД = -0.8F;

   BoryaModel(ModelPart корень) {
      super(корень, true);
   }

   public void prepareMobModel(WalkerEntity who, float шаг, float размах, float доля) {
      this.rightArmPose = who.isUsingItem() && who.getActiveItem().isOf(Items.field_8102) ? ArmPose.field_3403 : ArmPose.field_3409;
      this.leftArmPose = who.isUsingItem() && who.getActiveHand() == Hand.field_5810 && who.getActiveItem().isOf(Items.field_8255) ? ArmPose.field_3406 : ArmPose.field_3409;
      super.method_17086(who, шаг, размах, доля);
   }

   public void setupAnim(WalkerEntity who, float шаг, float размах, float время, float голова, float наклон) {
      super.method_17087(who, шаг, размах, время, голова, наклон);
      if (who.isInPose(EntityPose.field_18078)) {
         for(ModelPart часть : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
            часть.pitch = 0.0F;
            часть.yaw = 0.0F;
            часть.roll = 0.0F;
         }

         this.rightSleeve.copyTransform(this.rightArm);
         this.leftSleeve.copyTransform(this.leftArm);
         this.rightPants.copyTransform(this.rightLeg);
         this.leftPants.copyTransform(this.leftLeg);
      } else {
         boolean var10000;
         label38: {
            if (who instanceof BoryaEntity) {
               BoryaEntity боря = (BoryaEntity)who;
               if (боря.показывает()) {
                  var10000 = true;
                  break label38;
               }
            }

            var10000 = false;
         }

         boolean показывает = var10000;
         if (показывает || who.getOffHandStack().isIn(ItemTags.field_20344) || who.getOffHandStack().isIn(ItemTags.field_15527) || who.getOffHandStack().isIn(ItemTags.field_42611) || who.getOffHandStack().isIn(ItemTags.field_42612)) {
            this.leftArm.pitch = -0.8F;
            this.leftArm.yaw = 0.0F;
            this.leftArm.roll = 0.0F;
            this.leftSleeve.copyTransform(this.leftArm);
         }

      }
   }
}
