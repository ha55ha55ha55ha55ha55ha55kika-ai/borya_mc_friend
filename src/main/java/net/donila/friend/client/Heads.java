package net.donila.friend.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.AnimalModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelWithHead;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.Iterator;
import net.donila.friend.client.mixin.ModelHeads;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class Heads {
   private static final float СТЕРЖЕНЬ = 1.501F;

   private Heads() {
   }

   public static Vec3d где(Entity кто, float доля) {
      if (кто instanceof LivingEntity живой) {
         if (!живой.isBaby()) {
            EntityRenderer<?> рисует = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(кто);
            if (!(рисует instanceof LivingEntityRenderer)) {
               return null;
            }

            LivingEntityRenderer<?, ?> живойРисует = (LivingEntityRenderer)рисует;
            EntityModel модель = живойРисует.getModel();
            float тело = MathHelper.lerpAngleDegrees(доля, живой.prevBodyYaw, живой.bodyYaw);
            float голова = MathHelper.lerpAngleDegrees(доля, живой.prevHeadYaw, живой.headYaw);
            float наклон = MathHelper.lerp(доля, живой.prevPitch, живой.getPitch());
            поставить(модель, живой, доля, MathHelper.wrapDegrees(голова - тело), наклон);
            MatrixStack стек = new MatrixStack();
            стек.translate(MathHelper.lerp((double)доля, живой.prevX, живой.getX()), MathHelper.lerp((double)доля, живой.prevY, живой.getY()), MathHelper.lerp((double)доля, живой.prevZ, живой.getZ()));
            стек.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - тело));
            стек.scale(-1.0F, -1.0F, 1.0F);
            стек.scale(живой.getScale(), живой.getScale(), живой.getScale());
            стек.translate(0.0F, -1.501F, 0.0F);
            Лучший лучший = new Лучший();
            if (модель instanceof ModelWithHead) {
               ModelWithHead сГоловой = (ModelWithHead)модель;
               обойти(сГоловой.getHead(), стек, лучший, false);
            } else if (модель instanceof SinglePartEntityModel) {
               SinglePartEntityModel<?> дерево = (SinglePartEntityModel)модель;
               обойти(дерево.getPart(), стек, лучший, true);
            } else if (модель instanceof AnimalModel) {
               AnimalModel<?> список = (AnimalModel)модель;
               Iterator<ModelPart> головы = ((ModelHeads)список).mcfriend$headParts().iterator();

               while(головы.hasNext()) {
                  обойти((ModelPart)головы.next(), стек, лучший, false);
               }
            }

            if (лучший.объём < 0.0F) {
               return null;
            }

            return new Vec3d((double)лучший.середина.x(), (double)лучший.середина.y(), (double)лучший.середина.z());
         }
      }

      return null;
   }

   private static void обойти(ModelPart деталь, MatrixStack стек, Лучший лучший, boolean толькоГолова) {
      деталь.forEachCuboid(стек, (поза, путь, номер, кубик) -> {
         if (!толькоГолова || путь.contains("head")) {
            float объём = (кубик.maxX - кубик.minX) * (кубик.maxY - кубик.minY) * (кубик.maxZ - кубик.minZ);
            if (!(объём <= лучший.объём)) {
               лучший.объём = объём;
               лучший.середина.set((кубик.minX + кубик.maxX) / 32.0F, (кубик.minY + кубик.maxY) / 32.0F, (кубик.minZ + кубик.maxZ) / 32.0F);
               поза.getPositionMatrix().transformPosition(лучший.середина);
            }
         }
      });
   }

   private static void поставить(EntityModel модель, LivingEntity живой, float доля, float головаВбок, float наклон) {
      float шаг = живой.limbAnimator.getPos(доля);
      float размах = Math.min(1.0F, живой.limbAnimator.getSpeed(доля));
      float возраст = (float)живой.age + доля;
      модель.animateModel(живой, шаг, размах, доля);
      модель.setAngles(живой, шаг, размах, возраст, головаВбок, наклон);
   }

   @Environment(EnvType.CLIENT)
   private static final class Лучший {
      float объём = -1.0F;
      final Vector3f середина = new Vector3f();
   }
}
