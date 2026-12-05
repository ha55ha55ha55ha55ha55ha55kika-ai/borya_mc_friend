package net.donila.friend.face;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;


public class EyeWand extends Item {
   private static volatile Vec3d target;
   private static volatile RegistryKey<World> where;
   private static volatile Entity живое;

   public EyeWand(Item.Settings properties) {
      super(properties);
   }

   public static Vec3d target(World level) {
      RegistryKey<World> мир = where;
      if (мир != null && мир.equals(level.getRegistryKey())) {
         Entity кто = живое;
         if (кто != null) {
            if (!кто.isRemoved() && кто.getWorld() == level) {
               return кто.getEyePos();
            }

            живое = null;
         }

         return target;
      } else {
         return null;
      }
   }

   public static boolean alive() {
      Entity кто = живое;
      return кто != null && !кто.isRemoved();
   }

   public static void forget() {
      target = null;
      where = null;
      живое = null;
   }

   public ActionResult useOnBlock(ItemUsageContext context) {
      World level = context.getWorld();
      if (level.isClient) {
         return ActionResult.field_5812;
      } else {
         target = context.getHitPos();
         where = level.getRegistryKey();
         живое = null;
         сказать(context.getPlayer(), String.format("[глаза] смотрит сюда: %.1f %.1f %.1f", target.x, target.y, target.z));
         return ActionResult.field_21466;
      }
   }

   public ActionResult useOnEntity(ItemStack stack, PlayerEntity player, LivingEntity кто, Hand hand) {
      World level = player.getWorld();
      if (level.isClient) {
         return ActionResult.field_5812;
      } else {
         живое = кто;
         target = кто.getEyePos();
         where = level.getRegistryKey();
         сказать(player, "[глаза] смотрит на " + кто.getName().getString() + " — цель живая, плавание слабее");
         return ActionResult.field_21466;
      }
   }

   public TypedActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
      if (!level.isClient) {
         forget();
         сказать(player, "[глаза] отпустил, взгляд снова по ползункам");
      }

      return TypedActionResult.success(player.getStackInHand(hand), level.isClient);
   }

   private static void сказать(PlayerEntity кому, String что) {
      if (кому != null) {
         кому.sendMessage(Text.literal(что).formatted(Formatting.field_1080), true);
      }

   }

   public static float[] aim(Vec3d eye, Vec3d at, float headYaw, float headPitch, float sweep) {
      return Aim.pupil(eye.x, eye.y, eye.z, at.x, at.y, at.z, headYaw, headPitch, sweep);
   }
}
