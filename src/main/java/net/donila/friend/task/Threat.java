package net.donila.friend.task;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Optional;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;

public final class Threat {
   private static final double ТАРАН = (double)2.0F;

   private Threat() {
   }

   public static boolean угроза(Entity кто) {
      if (кто instanceof MobEntity моб) {
         if (моб.isAlive()) {
            if (наНас(цель(моб))) {
               return true;
            }

            if (моб instanceof Angerable) {
               Angerable нейтральный = (Angerable)моб;
               if (нейтральный.hasAngerTime()) {
                  if (нейтральный.isUniversallyAngry(моб.getWorld())) {
                     return true;
                  }

                  UUID на = нейтральный.getAngryAt();
                  if (на != null) {
                     World var5 = моб.getWorld();
                     if (var5 instanceof ServerWorld) {
                        ServerWorld мир = (ServerWorld)var5;
                        if (наНас(мир.getEntity(на))) {
                           return true;
                        }
                     }
                  }
               }
            }

            Optional<Vec3d> куда = память(моб.getBrain(), MemoryModuleType.field_33484);
            return куда.isPresent() && !моб.getWorld().getOtherEntities(моб, (new Box((Vec3d)куда.get(), (Vec3d)куда.get())).expand((double)2.0F), Threat::наНас).isEmpty();
         }
      }

      return false;
   }

   public static boolean занят(MobEntity кто) {
      return цель(кто) != null || память(кто.getBrain(), MemoryModuleType.field_33484).isPresent();
   }

   public static LivingEntity наКого(MobEntity кто) {
      return цель(кто);
   }

   private static LivingEntity цель(MobEntity кто) {
      LivingEntity цель = кто.getTarget();
      return цель != null && цель.isAlive() ? цель : (LivingEntity)память(кто.getBrain(), MemoryModuleType.field_22355).filter(LivingEntity::isAlive).orElse((Object)null);
   }

   private static <U> Optional<U> память(Brain<?> мозг, MemoryModuleType<U> какая) {
      return мозг.hasMemoryModule(какая) ? мозг.getOptionalRegisteredMemory(какая) : Optional.empty();
   }

   private static boolean наНас(Entity кто) {
      return кто instanceof PlayerEntity || кто instanceof BoryaEntity;
   }
}
