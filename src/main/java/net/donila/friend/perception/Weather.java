package net.donila.friend.perception;

import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap.Type;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.world.biome.Biome;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;

public final class Weather {
   public static volatile Biome.Precipitation навязано;
   public static final int ДАЛЬ = 32;
   static final int ОСМОТР = 20;
   private Сводка сейчас;
   private Столб вокруг;
   private int доОсмотра;

   public Weather() {
      this.сейчас = Weather.Сводка.ЯСНО;
   }

   public void tick(BoryaEntity who) {
      World мир = who.getWorld();
      BlockPos ноги = who.getBlockPos();
      if (--this.доОсмотра <= 0) {
         this.доОсмотра = 20;
         this.вокруг = ближний(мир, ноги);
      }

      this.сейчас = оценить(мир, ноги, голова(who), this.вокруг);
   }

   public Сводка сейчас() {
      return this.сейчас;
   }

   public boolean снаружиДождь() {
      Осадки что = this.сейчас.что();
      Где где = this.сейчас.где();
      return (что == Weather.Осадки.ДОЖДЬ || что == Weather.Осадки.ГРОЗА) && (где == Weather.Где.НА_НЁМ || где == Weather.Где.УКРЫТ);
   }

   public boolean вУкрытии() {
      return this.снаружиДождь() && this.сейчас.где() == Weather.Где.УКРЫТ;
   }

   public boolean вСухомУДождя() {
      Осадки что = this.сейчас.что();
      return this.вУкрытии() || (что == Weather.Осадки.ДОЖДЬ || что == Weather.Осадки.ГРОЗА) && this.сейчас.где() == Weather.Где.РЯДОМ;
   }

   public static BlockPos голова(BoryaEntity who) {
      BlockPos ноги = who.getBlockPos();
      return BlockPos.ofFloored((double)ноги.getX(), who.getBoundingBox().maxY, (double)ноги.getZ());
   }

   public static Сводка оценить(World мир, BlockPos ноги, BlockPos голова) {
      return оценить(мир, ноги, голова, ближний(мир, ноги));
   }

   private static Сводка оценить(World мир, BlockPos ноги, BlockPos голова, Столб вокруг) {
      if (бываетПогода(мир) && мир.isRaining()) {
         Biome.Precipitation наНогах = падает(мир, ноги);
         Biome.Precipitation наГолове = падает(мир, голова);
         Biome.Precipitation наНём = наНогах != Precipitation.field_9382 && наГолове != Precipitation.field_9382 ? (наНогах != Precipitation.field_9384 ? наНогах : наГолове) : Precipitation.field_9382;
         if (наНём != Precipitation.field_9384) {
            return new Сводка(осадки(мир, наНём), Weather.Где.НА_НЁМ, Weather.Крыша.НЕТ, (double)0.0F);
         } else {
            BlockPos верх = мир.getTopPosition(Type.field_13197, ноги);
            Biome.Precipitation тут = верх.getY() > ноги.getY() ? ((Biome)мир.getBiome(верх).comp_349()).getPrecipitation(верх) : Precipitation.field_9384;
            double доВерха = (double)(верх.getY() - ноги.getY());
            if (тут == Precipitation.field_9384 || !(доВерха <= (double)32.0F) && вокруг == null) {
               return тут == Precipitation.field_9384 && вокруг != null ? new Сводка(осадки(мир, вокруг.осадки()), Weather.Где.РЯДОМ, Weather.Крыша.НЕТ, вокруг.даль()) : Weather.Сводка.ЯСНО;
            } else {
               return new Сводка(осадки(мир, тут), Weather.Где.УКРЫТ, крыша(мир, ноги, голова, верх), доВерха);
            }
         }
      } else {
         return Weather.Сводка.ЯСНО;
      }
   }

   private static boolean бываетПогода(World мир) {
      return мир.getDimension().comp_642() && !мир.getDimension().comp_643();
   }

   public static Biome.Precipitation падает(World мир, BlockPos где) {
      return мир.isRaining() && мир.isSkyVisible(где) && мир.getTopPosition(Type.field_13197, где).getY() <= где.getY() ? ((Biome)мир.getBiome(где).comp_349()).getPrecipitation(где) : Precipitation.field_9384;
   }

   private static Осадки осадки(World мир, Biome.Precipitation что) {
      if (что == Precipitation.field_9383) {
         return Weather.Осадки.СНЕГ;
      } else {
         return мир.isThundering() ? Weather.Осадки.ГРОЗА : Weather.Осадки.ДОЖДЬ;
      }
   }

   private static Крыша крыша(World мир, BlockPos ноги, BlockPos голова, BlockPos верх) {
      BlockPos.Mutable где = new BlockPos.Mutable();

      for(int y = Math.max(ноги.getY() + 1, голова.getY()); y < верх.getY(); ++y) {
         BlockState блок = мир.getBlockState(где.set(ноги.getX(), y, ноги.getZ()));
         if (блок.getBlock() instanceof LeavesBlock) {
            return Weather.Крыша.ЛИСТВА;
         }

         if (!блок.getFluidState().isEmpty()) {
            return Weather.Крыша.ВОДА;
         }

         if (блок.blocksMovement()) {
            return Weather.Крыша.КРЫША;
         }
      }

      return Weather.Крыша.КРЫША;
   }

   static Столб ближний(World мир, BlockPos ноги) {
      if (бываетПогода(мир) && мир.isRaining()) {
         Столб лучший = null;
         BlockPos.Mutable где = new BlockPos.Mutable();
         Map<Long, Biome.Precipitation> кусочки = new HashMap();

         for(int dx = -32; dx <= 32; ++dx) {
            for(int dz = -32; dz <= 32; ++dz) {
               if (dx * dx + dz * dz <= 1024) {
                  int x = ноги.getX() + dx;
                  int z = ноги.getZ() + dz;
                  if (мир.isChunkLoaded(x >> 4, z >> 4)) {
                     int y = мир.getTopY(Type.field_13197, x, z);
                     int dy = y - ноги.getY();
                     double даль = Math.sqrt((double)(dx * dx + dz * dz + dy * dy));
                     if (!(даль > (double)32.0F) && (лучший == null || !(даль >= лучший.даль()))) {
                        где.set(x, y, z);
                        Biome.Precipitation что = (Biome.Precipitation)кусочки.computeIfAbsent(BlockPos.asLong(x >> 2, y >> 2, z >> 2), (к) -> ((Biome)мир.getBiomeForNoiseGen(x >> 2, y >> 2, z >> 2).comp_349()).getPrecipitation(где));
                        if (что != Precipitation.field_9384) {
                           лучший = new Столб(где.toImmutable(), что, даль);
                        }
                     }
                  }
               }
            }
         }

         return лучший;
      } else {
         return null;
      }
   }

   public static enum Осадки {
      ЯСНО("ясно"),
      ДОЖДЬ("дождь"),
      ГРОЗА("гроза"),
      СНЕГ("снег");

      public final String слово;

      private Осадки(String слово) {
         this.слово = слово;
      }

      // $FF: synthetic method
      private static Осадки[] $values() {
         return new Осадки[]{ЯСНО, ДОЖДЬ, ГРОЗА, СНЕГ};
      }
   }

   public static enum Где {
      НЕТ(""),
      НА_НЁМ("льёт на меня"),
      УКРЫТ("в укрытии"),
      РЯДОМ("рядом");

      public final String слово;

      private Где(String слово) {
         this.слово = слово;
      }

      // $FF: synthetic method
      private static Где[] $values() {
         return new Где[]{НЕТ, НА_НЁМ, УКРЫТ, РЯДОМ};
      }
   }

   public static enum Крыша {
      НЕТ(""),
      КРЫША("крышей"),
      ЛИСТВА("листвой"),
      ВОДА("водой");

      public final String слово;

      private Крыша(String слово) {
         this.слово = слово;
      }

      // $FF: synthetic method
      private static Крыша[] $values() {
         return new Крыша[]{НЕТ, КРЫША, ЛИСТВА, ВОДА};
      }
   }

   public static record Сводка(Осадки что, Где где, Крыша чем, double даль) {
      public static final Сводка ЯСНО;

      public String словами() {
         String var10000;
         switch (this.где.ordinal()) {
            case 0 -> var10000 = this.что.слово;
            case 1 -> var10000 = this.что.слово + ", " + this.где.слово;
            case 2 -> var10000 = this.что.слово + ", " + this.где.слово + " " + this.чем.слово;
            case 3 -> var10000 = String.format(Locale.ROOT, "%s рядом, %.0f бл", this.что.слово, this.даль);
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         return var10000;
      }

      public boolean тоЖе(Сводка другая) {
         return this.что == другая.что && this.где == другая.где && this.чем == другая.чем;
      }

      static {
         ЯСНО = new Сводка(Weather.Осадки.ЯСНО, Weather.Где.НЕТ, Weather.Крыша.НЕТ, (double)-1.0F);
      }
   }

   static record Столб(BlockPos верх, Biome.Precipitation осадки, double даль) {
   }
}
