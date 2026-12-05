package net.donila.friend.wood;

import net.minecraft.block.Block;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

public final class Chops {
   static final int ПОМНИТ = 5;
   public static final long ПЕРЕРЫВ = 600L;
   private static volatile Помнит сейчас = new Помнит();

   private Chops() {
   }

   public static void register() {
      ServerWorldEvents.LOAD.register((ServerWorldEvents.Load)(сервер, мир) -> {
         if (мир.getRegistryKey() == World.OVERWORLD) {
            сейчас = Chops.Помнит.of(мир);
         }

      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerLifecycleEvents.ServerStopped)(сервер) -> сейчас = new Помнит());
      PlayerBlockBreakEvents.AFTER.register((PlayerBlockBreakEvents.After)(мир, игрок, где, что, блок) -> {
         if (игрок instanceof ServerPlayerEntity кто) {
            if (мир instanceof ServerWorld сервер) {
               if (Trees.бревно(что)) {
                  if (!листваРядом(сервер, где)) {
                     return;
                  }

                  Chops.Помнит.of(сервер).рубка(кто.getUuid(), new Рубка(сервер.getTime(), где.toImmutable(), что.getBlock(), Axes.ступень(кто.getMainHandStack())));
                  return;
               }
            }
         }

      });
   }

   static boolean листваРядом(ServerWorld мир, BlockPos где) {
      for(BlockPos p : BlockPos.iterate(где.method_10069(-2, -1, -2), где.method_10069(2, 3, 2))) {
         if (Trees.живаяЛиства(мир.getBlockState(p))) {
            return true;
         }
      }

      return false;
   }

   public static Set<Block> породы(ServerWorld мир, UUID кто) {
      Set<Block> породы = new LinkedHashSet(Chops.Помнит.of(мир).породы(кто));
      if (кто != null) {
         PlayerEntity var4 = мир.getPlayerByUuid(кто);
         if (var4 instanceof ServerPlayerEntity) {
            ServerPlayerEntity игрок = (ServerPlayerEntity)var4;

            for(ItemStack s : игрок.getInventory().main) {
               if (s.isIn(ItemTags.field_15539)) {
                  Item var7 = s.getItem();
                  if (var7 instanceof BlockItem) {
                     BlockItem б = (BlockItem)var7;
                     породы.add(б.getBlock());
                  }
               }
            }
         }
      }

      return породы;
   }

   public static long серия(UUID кто) {
      return сейчас.серия(кто);
   }

   public static void забыть(UUID кто) {
      сейчас.забыть(кто);
   }

   public static void рубил(ServerPlayerEntity кто, BlockPos где, Block порода, int топор) {
      Chops.Помнит.of(кто.getServerWorld()).рубка(кто.getUuid(), new Рубка(кто.getServerWorld().getTime(), где.toImmutable(), порода, топор));
   }

   public static Рубка последняя(UUID кто) {
      return сейчас.последняя(кто);
   }

   public static record Рубка(long когда, BlockPos где, Block порода, int топор) {
   }

   public static final class Помнит extends PersistentState {
      static final PersistentState.Type<Помнит> FACTORY = new PersistentState.Type(Помнит::new, Помнит::load, (DataFixTypes)null);
      static final String ИМЯ = "mcfriend_chops";
      private final Map<UUID, Deque<Identifier>> породы = new HashMap();
      private final Map<UUID, Deque<Рубка>> рубки = new HashMap();
      private final Map<UUID, Long> серии = new HashMap();
      static final String РУБКИ = "рубки";
      static final String СЕРИИ = "серии";

      public static Помнит of(ServerWorld мир) {
         return (Помнит)мир.getServer().getOverworld().getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_chops");
      }

      void рубка(UUID кто, Рубка р) {
         Deque<Рубка> мои = (Deque)this.рубки.computeIfAbsent(кто, (к) -> new ArrayDeque());
         if (мои.isEmpty() || р.когда() - ((Рубка)мои.peekFirst()).когда() > 600L) {
            this.серии.put(кто, р.когда());
         }

         мои.addFirst(р);

         while(мои.size() > 40) {
            мои.removeLast();
         }

         this.срубил(кто, р.порода());
         this.markDirty();
      }

      Рубка последняя(UUID кто) {
         Deque<Рубка> мои = (Deque)this.рубки.get(кто);
         return мои != null && !мои.isEmpty() ? (Рубка)мои.peekFirst() : null;
      }

      long серия(UUID кто) {
         return (Long)this.серии.getOrDefault(кто, -1L);
      }

      void забыть(UUID кто) {
         boolean было = this.рубки.remove(кто) != null;
         было |= this.серии.remove(кто) != null;
         if (было) {
            this.markDirty();
         }

      }

      void срубил(UUID кто, Block порода) {
         Identifier имя = Registries.BLOCK.getId(порода);
         Deque<Identifier> мои = (Deque)this.породы.computeIfAbsent(кто, (к) -> new ArrayDeque());
         if (!имя.equals(мои.peekFirst())) {
            мои.remove(имя);
            мои.addFirst(имя);

            while(мои.size() > 5) {
               мои.removeLast();
            }

            this.markDirty();
         }
      }

      public List<Block> породы(UUID кто) {
         List<Block> всё = new ArrayList();

         for(Identifier имя : (Deque)this.породы.getOrDefault(кто, new ArrayDeque())) {
            Optional var10000 = Registries.BLOCK.getOrEmpty(имя);
            Objects.requireNonNull(всё);
            var10000.ifPresent(всё::add);
         }

         return всё;
      }

      public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
         for(Map.Entry<UUID, Deque<Identifier>> е : this.породы.entrySet()) {
            NbtList список = new NbtList();

            for(Identifier имя : (Deque)е.getValue()) {
               список.add(NbtString.of(имя.toString()));
            }

            tag.put(((UUID)е.getKey()).toString(), список);
         }

         NbtCompound рубки = new NbtCompound();

         for(Map.Entry<UUID, Deque<Рубка>> е : this.рубки.entrySet()) {
            NbtList список = new NbtList();

            for(Рубка р : (Deque)е.getValue()) {
               NbtCompound одна = new NbtCompound();
               одна.putLong("когда", р.когда());
               одна.putLong("где", р.где().asLong());
               одна.putString("порода", Registries.BLOCK.getId(р.порода()).toString());
               одна.putInt("топор", р.топор());
               список.add(одна);
            }

            рубки.put(((UUID)е.getKey()).toString(), список);
         }

         tag.put("рубки", рубки);
         NbtCompound серии = new NbtCompound();
         this.серии.forEach((кто, с) -> серии.putLong(кто.toString(), с));
         tag.put("серии", серии);
         return tag;
      }

      public static Помнит load(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
         Помнит п = new Помнит();
         NbtCompound рубки = tag.getCompound("рубки");

         for(String кто : рубки.getKeys()) {
            try {
               Deque<Рубка> мои = new ArrayDeque();

               for(NbtElement т : рубки.getList(кто, 10)) {
                  NbtCompound одна = (NbtCompound)т;
                  Identifier имя = Identifier.tryParse(одна.getString("порода"));
                  Block порода = имя == null ? null : (Block)Registries.BLOCK.getOrEmpty(имя).orElse((Object)null);
                  if (порода != null) {
                     мои.addLast(new Рубка(одна.getLong("когда"), BlockPos.fromLong(одна.getLong("где")), порода, одна.getInt("топор")));
                  }
               }

               п.рубки.put(UUID.fromString(кто), мои);
            } catch (IllegalArgumentException var14) {
            }
         }

         NbtCompound серии = tag.getCompound("серии");

         for(String кто : серии.getKeys()) {
            try {
               п.серии.put(UUID.fromString(кто), серии.getLong(кто));
            } catch (IllegalArgumentException var12) {
            }
         }

         for(String кто : tag.getKeys()) {
            try {
               Deque<Identifier> мои = new ArrayDeque();

               for(NbtElement т : tag.getList(кто, 8)) {
                  Identifier имя = Identifier.tryParse(т.asString());
                  if (имя != null) {
                     мои.addLast(имя);
                  }
               }

               п.породы.put(UUID.fromString(кто), мои);
            } catch (IllegalArgumentException var13) {
            }
         }

         return п;
      }
   }
}
