package net.donila.friend.home;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

public final class Presence extends PersistentState {
   private static final String ИМЯ = "mcfriend_presence";
   public static final PersistentState.Type<Presence> FACTORY = new PersistentState.Type(Presence::new, Presence::load, (DataFixTypes)null);
   public static final long ПОЛУРАСПАД = 120000L;
   private static final int РЯДОМ = 6;
   private static final int КЛЕТКА = 2;
   private static final double ЗАБЫТО = (double)1.0F;
   private final Map<UUID, Long2ObjectOpenHashMap<Копилка>> игроки = new HashMap();

   public static Presence of(ServerWorld level) {
      return (Presence)level.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_presence");
   }

   public static void тик(MinecraftServer server) {
      if (server.getTicks() % 20 == 0) {
         for(ServerPlayerEntity игрок : server.getPlayerManager().getPlayerList()) {
            if (!игрок.isSpectator()) {
               ServerWorld level = игрок.getServerWorld();
               BlockPos где = игрок.getBlockPos();
               if (Placed.of(level).естьРядом(где, 6)) {
                  of(level).побыть(игрок.getUuid(), где, level.isNight() ? (double)2.0F : (double)1.0F, level.getTime());
               }
            }
         }

         if (server.getTicks() % 1200 == 0) {
            for(ServerWorld level : server.getWorlds()) {
               of(level).подмести(level.getTime());
            }
         }

      }
   }

   private static long клетка(BlockPos где) {
      return BlockPos.asLong(где.getX() >> 2, где.getY() >> 2, где.getZ() >> 2);
   }

   private static double тает(double секунд, long было, long сейчас) {
      return секунд * Math.pow((double)0.5F, (double)Math.max(0L, сейчас - было) / (double)120000.0F);
   }

   public void побыть(UUID кто, BlockPos где, double секунд, long сейчас) {
      Копилка к = (Копилка)((Long2ObjectOpenHashMap)this.игроки.computeIfAbsent(кто, (u) -> new Long2ObjectOpenHashMap())).computeIfAbsent(клетка(где), (ключ) -> new Копилка());
      к.секунд = тает(к.секунд, к.тик, сейчас) + секунд;
      к.тик = сейчас;
      this.markDirty();
   }

   public double сколько(UUID кто, Zones.Зона зона, int запас, long сейчас) {
      double сумма = (double)0.0F;

      for(Map.Entry<UUID, Long2ObjectOpenHashMap<Копилка>> игрок : this.игроки.entrySet()) {
         if (кто == null || кто.equals(игрок.getKey())) {
            ObjectIterator var10 = ((Long2ObjectOpenHashMap)игрок.getValue()).long2ObjectEntrySet().iterator();

            while(var10.hasNext()) {
               Long2ObjectMap.Entry<Копилка> е = (Long2ObjectMap.Entry)var10.next();
               long ключ = е.getLongKey();
               double cx = (double)(BlockPos.unpackLongX(ключ) << 2) + (double)2.0F;
               double cy = (double)(BlockPos.unpackLongY(ключ) << 2) + (double)2.0F;
               double cz = (double)(BlockPos.unpackLongZ(ключ) << 2) + (double)2.0F;
               if (!(cy < (double)(зона.низ() - запас)) && !(cy > (double)(зона.верх() + запас)) && HomeGuess.рядом(зона, cx, cz, запас)) {
                  сумма += тает(((Копилка)е.getValue()).секунд, ((Копилка)е.getValue()).тик, сейчас);
               }
            }
         }
      }

      return сумма;
   }

   public long последний(UUID кто, double x, double z, int низ, int верх, double радиус) {
      Long2ObjectOpenHashMap<Копилка> клетки = (Long2ObjectOpenHashMap)this.игроки.get(кто);
      long когда = Long.MIN_VALUE;
      if (клетки == null) {
         return когда;
      } else {
         ObjectIterator var13 = клетки.long2ObjectEntrySet().iterator();

         while(var13.hasNext()) {
            Long2ObjectMap.Entry<Копилка> е = (Long2ObjectMap.Entry)var13.next();
            long ключ = е.getLongKey();
            double cx = (double)(BlockPos.unpackLongX(ключ) << 2) + (double)2.0F;
            double cy = (double)(BlockPos.unpackLongY(ключ) << 2) + (double)2.0F;
            double cz = (double)(BlockPos.unpackLongZ(ключ) << 2) + (double)2.0F;
            if (cy >= (double)низ - радиус && cy <= (double)верх + радиус && Math.hypot(cx - x, cz - z) <= радиус) {
               когда = Math.max(когда, ((Копилка)е.getValue()).тик);
            }
         }

         return когда;
      }
   }

   public void подмести(long сейчас) {
      boolean было = false;

      for(Long2ObjectOpenHashMap<Копилка> клетки : this.игроки.values()) {
         было |= клетки.values().removeIf((к) -> тает(к.секунд, к.тик, сейчас) < (double)1.0F);
      }

      this.игроки.values().removeIf(Map::isEmpty);
      if (было) {
         this.markDirty();
      }

   }

   public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
      NbtList список = new NbtList();

      for(Map.Entry<UUID, Long2ObjectOpenHashMap<Копилка>> игрок : this.игроки.entrySet()) {
         int n = ((Long2ObjectOpenHashMap)игрок.getValue()).size();
         long[] ключи = new long[n];
         int[] секунды = new int[n];
         long[] тики = new long[n];
         int i = 0;

         for(ObjectIterator var11 = ((Long2ObjectOpenHashMap)игрок.getValue()).long2ObjectEntrySet().iterator(); var11.hasNext(); ++i) {
            Long2ObjectMap.Entry<Копилка> е = (Long2ObjectMap.Entry)var11.next();
            ключи[i] = е.getLongKey();
            секунды[i] = Float.floatToIntBits((float)((Копилка)е.getValue()).секунд);
            тики[i] = ((Копилка)е.getValue()).тик;
         }

         NbtCompound один = new NbtCompound();
         один.putUuid("player", (UUID)игрок.getKey());
         один.put("cells", new NbtLongArray(ключи));
         один.put("seconds", new NbtIntArray(секунды));
         один.put("ticks", new NbtLongArray(тики));
         список.add(один);
      }

      tag.put("players", список);
      return tag;
   }

   public static Presence load(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
      Presence p = new Presence();
      NbtList список = tag.getList("players", 10);

      for(int i = 0; i < список.size(); ++i) {
         NbtCompound один = список.getCompound(i);
         long[] ключи = один.getLongArray("cells");
         int[] секунды = один.getIntArray("seconds");
         long[] тики = один.getLongArray("ticks");
         Long2ObjectOpenHashMap<Копилка> клетки = new Long2ObjectOpenHashMap();

         for(int j = 0; j < Math.min(ключи.length, Math.min(секунды.length, тики.length)); ++j) {
            Копилка к = new Копилка();
            к.секунд = (double)Float.intBitsToFloat(секунды[j]);
            к.тик = тики[j];
            клетки.put(ключи[j], к);
         }

         if (!клетки.isEmpty()) {
            p.игроки.put(один.getUuid("player"), клетки);
         }
      }

      return p;
   }

   private static final class Копилка {
      double секунд;
      long тик;
   }
}
