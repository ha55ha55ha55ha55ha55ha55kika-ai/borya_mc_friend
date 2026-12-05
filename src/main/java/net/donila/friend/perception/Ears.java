package net.donila.friend.perception;

import net.minecraft.entity.Entity.RemovalReason;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.EntityPositionSource;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.PositionSource;
import net.minecraft.world.event.listener.GameEventListener;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;

public final class Ears implements GameEventListener {
   public static final int СЛЫШНО = 16;
   private static final int ПОМНИТ = 100;
   private static final int НЕ_БОЛЬШЕ = 32;
   private final PositionSource где;
   private final ArrayDeque<Звук> звуки = new ArrayDeque();
   private static final List<RegistryEntry.Reference<GameEvent>> СЛУШАЕМ;
   public static final int МОЛНИЮ_СЛЫШНО = 48;
   public static final int ВЗРЫВ_СЛЫШНО = 25;
   private final List<Entity> вотВот = new ArrayList();
   private final LinkedHashSet<Integer> молнии = new LinkedHashSet();

   public Ears(Entity who) {
      this.где = new EntityPositionSource(who, 1.0F);
   }

   public PositionSource getPositionSource() {
      return this.где;
   }

   public int getRange() {
      return 16;
   }

   private static boolean слушаем(RegistryEntry<GameEvent> что) {
      for(RegistryEntry.Reference<GameEvent> какой : СЛУШАЕМ) {
         if (что.matchesKey(какой.registryKey())) {
            return true;
         }
      }

      return false;
   }

   public void взрывы(Entity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         long var8 = мир.getTime();

         for(Entity был : this.вотВот) {
            if (был.getRemovalReason() == RemovalReason.DISCARDED) {
               Vec3d где = был.getPos();
               if (!this.есть(var8, (з) -> з.это(GameEvent.field_28178) && var8 - з.когда() <= 2L && з.где().distanceTo(где) < (double)4.0F)) {
                  this.запомнить(new Звук(GameEvent.field_28178, где, был, var8));
               }
            }
         }

         this.вотВот.clear();
         this.вотВот.addAll(мир.getOtherEntities(who, who.getBoundingBox().expand((double)25.0F), (кто) -> кто.distanceTo(who) <= 25.0F && рванёт(кто)));
      }
   }

   private static boolean рванёт(Entity кто) {
      if (!кто.isAlive()) {
         return false;
      } else if (кто instanceof TntEntity) {
         TntEntity динамит = (TntEntity)кто;
         return динамит.getFuse() <= 2;
      } else if (кто instanceof CreeperEntity) {
         CreeperEntity крипер = (CreeperEntity)кто;
         return крипер.getClientFuseTime(1.0F) >= 1.0F;
      } else {
         boolean var10000;
         if (кто instanceof TntMinecartEntity) {
            TntMinecartEntity вагонетка = (TntMinecartEntity)кто;
            if (вагонетка.isPrimed() && вагонетка.getFuseTicks() <= 2) {
               var10000 = true;
               return var10000;
            }
         }

         var10000 = false;
         return var10000;
      }
   }

   public void небо(Entity who) {
      World var3 = who.getWorld();
      if (var3 instanceof ServerWorld мир) {
         for(LightningEntity удар : мир.getEntitiesByClass(LightningEntity.class, who.getBoundingBox().expand((double)48.0F), (ударx) -> ударx.isAlive() && ударx.distanceTo(who) <= 48.0F)) {
            if (this.молнии.add(удар.getId())) {
               while(this.молнии.size() > 16) {
                  Iterator<Integer> и = this.молнии.iterator();
                  и.next();
                  и.remove();
               }

               this.запомнить(new Звук(GameEvent.field_28152, удар.getPos(), удар, мир.getTime()));
            }
         }

      }
   }

   public boolean listen(ServerWorld мир, RegistryEntry<GameEvent> что, GameEvent.Emitter откуда, Vec3d где) {
      if (!слушаем(что)) {
         return false;
      } else {
         this.запомнить(new Звук(что, где, откуда.comp_713(), мир.getTime()));
         return true;
      }
   }

   private void запомнить(Звук з) {
      this.забыть(з.когда());
      this.звуки.addLast(з);

      while(this.звуки.size() > 32) {
         this.звуки.removeFirst();
      }

   }

   public boolean есть(long сейчас, Predicate<Звук> какой) {
      this.забыть(сейчас);

      for(Звук з : this.звуки) {
         if (какой.test(з)) {
            return true;
         }
      }

      return false;
   }

   public Звук найти(long сейчас, Predicate<Звук> какой) {
      this.забыть(сейчас);

      for(Звук з : this.звуки) {
         if (какой.test(з)) {
            return з;
         }
      }

      return null;
   }

   public Звук взять(long сейчас, Predicate<Звук> какой) {
      this.забыть(сейчас);
      Iterator<Звук> и = this.звуки.iterator();

      while(и.hasNext()) {
         Звук з = (Звук)и.next();
         if (какой.test(з)) {
            и.remove();
            return з;
         }
      }

      return null;
   }

   private void забыть(long сейчас) {
      while(!this.звуки.isEmpty() && сейчас - ((Звук)this.звуки.peekFirst()).когда() > 100L) {
         this.звуки.removeFirst();
      }

   }

   public static String словами(RegistryEntry<GameEvent> что) {
      return (String)что.getKey().map(RegistryKey::getValue).map(Object::toString).orElse("?");
   }

   static {
      СЛУШАЕМ = List.of(GameEvent.field_28178, GameEvent.field_28727, GameEvent.field_28165, GameEvent.field_28164, GameEvent.field_28176, GameEvent.field_28168, GameEvent.field_28735);
   }

   public static record Звук(RegistryEntry<GameEvent> что, Vec3d где, Entity кто, long когда) {
      public boolean это(RegistryEntry.Reference<GameEvent> какой) {
         return this.что.matchesKey(какой.registryKey());
      }
   }
}
