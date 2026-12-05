package net.donila.friend.diary;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.world.biome.Biome;


public final class When {
   private When() {
   }

   public static String словами(World мир, BlockPos где) {
      String пора = пора(мир.getTimeOfDay());
      String погода = погода(мир, где);
      return погода.isEmpty() ? пора : пора + ", " + погода;
   }

   public static String пора(long часы) {
      long т = Math.floorMod(часы, 24000L);
      if (т >= 500L && т < 23000L) {
         if (т < 4000L) {
            return "утро";
         } else if (т < 5500L) {
            return "почти день";
         } else if (т < 7500L) {
            return "день";
         } else if (т < 10500L) {
            return "вторая половина дня";
         } else if (т < 13000L) {
            return "вечер";
         } else {
            return т < 22000L ? "ночь" : "перед рассветом";
         }
      } else {
         return "рассвет";
      }
   }

   static String погода(World мир, BlockPos где) {
      if (!мир.getLevelProperties().isRaining()) {
         return "";
      } else {
         Biome.Precipitation осадки = ((Biome)мир.getBiome(где).comp_349()).getPrecipitation(где);
         if (осадки == Precipitation.field_9384) {
            return "";
         } else if (осадки == Precipitation.field_9383) {
            return "снег";
         } else {
            return мир.getLevelProperties().isThundering() ? "гроза" : "дождь";
         }
      }
   }
}
