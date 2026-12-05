package net.donila.friend.task;

import net.minecraft.block.AbstractChestBlock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AbstractTorchBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;

public final class Sights {
   private static final int LIMIT = 256;
   static final double ПОЛЕ = (double)60.0F;
   private static final double НЕБО_ДАЛЬ = (double)96.0F;
   private static final int ЯРКО = 10;
   private static final int ПРИМЕТ_ВИДА = 12;

   private Sights() {
   }

   static boolean живое(Entity кто) {
      return кто.isAlive() && (кто instanceof AnimalEntity || Lines.знаем(кто)) && !Threat.угроза(кто) && !Lines.боится(кто);
   }

   static boolean видно(Entity who, Entity кого) {
      return видно(who, who.getEyePos(), кого);
   }

   public static boolean видитТебя(Entity who, Entity ты) {
      return видно(who, ты);
   }

   static BlockPos откудаВидно(BoryaEntity who, Entity ты) {
      return Spots.near(who.getWorld(), Spots.of(who.getWorld()), ты.getBlockPos(), 2, 4, 4, 3, who.getBlockPos(), (double)who.getHeight(), (место) -> видноОттуда(who, место, ты));
   }

   public static boolean передГлазами(Entity who, Vec3d точка) {
      Vec3d до = точка.subtract(who.getEyePos());
      double длина = до.length();
      if (длина < 0.01) {
         return true;
      } else {
         return who.getRotationVec(1.0F).dotProduct(до) / длина >= Math.cos(Math.toRadians((double)60.0F));
      }
   }

   static boolean видит(Entity who, Entity кого) {
      return передГлазами(who, кого.getBoundingBox().getCenter()) && видно(who, кого);
   }

   static boolean видитЧасть(Entity who, Entity кого) {
      if (кого.getWorld() != who.getWorld()) {
         return false;
      } else {
         Vec3d глаза = who.getEyePos();

         for(Vec3d точка : точки(кого.getBoundingBox())) {
            if (передГлазами(who, точка) && видноТочку(who, глаза, точка)) {
               return true;
            }
         }

         return false;
      }
   }

   static boolean видноЧасть(Entity who, Entity кого) {
      if (кого.getWorld() != who.getWorld()) {
         return false;
      } else {
         Vec3d глаза = who.getEyePos();

         for(Vec3d точка : точки(кого.getBoundingBox())) {
            if (видноТочку(who, глаза, точка)) {
               return true;
            }
         }

         return false;
      }
   }

   static boolean видитЧастьСпереди(Entity who, Entity кого) {
      if (кого.getWorld() != who.getWorld()) {
         return false;
      } else {
         Vec3d глаза = who.getEyePos();
         double смотритX = -Math.sin(Math.toRadians((double)who.getHeadYaw()));
         double смотритZ = Math.cos(Math.toRadians((double)who.getHeadYaw()));

         for(Vec3d точка : точки(кого.getBoundingBox())) {
            double dx = точка.x - глаза.x;
            double dz = точка.z - глаза.z;
            boolean спереди = dx * dx + dz * dz < 1.0E-4 || смотритX * dx + смотритZ * dz >= (double)0.0F;
            if (спереди && видноТочку(who, глаза, точка)) {
               return true;
            }
         }

         return false;
      }
   }

   private static List<Vec3d> точки(Box коробка) {
      Box внутри = коробка.contract(0.1);
      Vec3d середина = коробка.getCenter();
      List<Vec3d> точки = new ArrayList();
      точки.add(середина);
      точки.add(new Vec3d(середина.x, внутри.maxY, середина.z));

      for(double x : new double[]{внутри.minX, внутри.maxX}) {
         for(double y : new double[]{внутри.minY, внутри.maxY}) {
            for(double z : new double[]{внутри.minZ, внутри.maxZ}) {
               точки.add(new Vec3d(x, y, z));
            }
         }
      }

      return точки;
   }

   static boolean видитТочку(Entity who, Vec3d точка) {
      return передГлазами(who, точка) && видноКлетку(who, BlockPos.ofFloored(точка));
   }

   static boolean видноОттуда(Entity who, BlockPos стоять, Entity кого) {
      return видно(who, new Vec3d((double)стоять.getX() + (double)0.5F, (double)((float)стоять.getY() + who.getStandingEyeHeight()), (double)стоять.getZ() + (double)0.5F), кого);
   }

   private static boolean видно(Entity who, Vec3d от, Entity кого) {
      return кого.getWorld() != who.getWorld() ? false : видноТочку(who, от, кого.getEyePos());
   }

   static boolean видноТочку(Entity who, Vec3d от, Vec3d до) {
      if (от.squaredDistanceTo(до) > (double)16384.0F) {
         return false;
      } else {
         World мир = who.getWorld();
         Boolean заслонило = (Boolean)BlockView.raycast(от, до, ShapeContext.of(who), (тело, клетка) -> {
            BlockState блок = мир.getBlockState(клетка);
            if (сквозной(блок)) {
               return null;
            } else {
               return блок.getCameraCollisionShape(мир, клетка, тело).raycast(от, до, клетка) != null ? Boolean.TRUE : null;
            }
         }, (тело) -> Boolean.FALSE);
         return !заслонило;
      }
   }

   static boolean небоВидно(Entity who, Vec3d куда) {
      return открыто(who, куда, (double)96.0F);
   }

   static boolean открыто(Entity who, Vec3d куда, double даль) {
      World мир = who.getWorld();
      Vec3d от = who.getEyePos();
      Vec3d до = от.add(куда.normalize().multiply(даль));
      int верх = мир.getTopY();
      Boolean заслонило = (Boolean)BlockView.raycast(от, до, ShapeContext.of(who), (тело, клетка) -> {
         if (клетка.getY() < верх && мир.canSetBlock(клетка)) {
            BlockState блок = мир.getBlockState(клетка);
            if (сквозной(блок)) {
               return null;
            } else {
               return блок.getCameraCollisionShape(мир, клетка, тело).raycast(от, до, клетка) != null ? Boolean.TRUE : null;
            }
         } else {
            return Boolean.FALSE;
         }
      }, (тело) -> Boolean.FALSE);
      return !заслонило;
   }

   static double открытоНа(Entity who, Vec3d куда, double даль) {
      World мир = who.getWorld();
      Vec3d от = who.getEyePos();
      Vec3d до = от.add(куда.normalize().multiply(даль));
      int верх = мир.getTopY();
      return (Double)BlockView.raycast(от, до, ShapeContext.of(who), (тело, клетка) -> {
         if (клетка.getY() < верх && мир.canSetBlock(клетка)) {
            BlockState блок = мир.getBlockState(клетка);
            if (сквозной(блок)) {
               return null;
            } else {
               BlockHitResult попал = блок.getCameraCollisionShape(мир, клетка, тело).raycast(от, до, клетка);
               return попал != null ? попал.getPos().distanceTo(от) : null;
            }
         } else {
            return даль;
         }
      }, (тело) -> даль);
   }

   static boolean видноКлетку(Entity who, BlockPos где) {
      return видноДоКлетки(who, где, Vec3d.ofCenter(где));
   }

   public static boolean видноВКлетке(Entity who, BlockPos где) {
      Vec3d с = Vec3d.ofCenter(где);
      Vec3d[] точки = new Vec3d[]{с, с.add((double)0.0F, 0.45, (double)0.0F), с.add(0.45, 0.2, (double)0.0F), с.add(-0.45, 0.2, (double)0.0F), с.add((double)0.0F, 0.2, 0.45), с.add((double)0.0F, 0.2, -0.45)};

      for(Vec3d точка : точки) {
         if (видноДоКлетки(who, где, точка)) {
            return true;
         }
      }

      return false;
   }

   private static boolean видноДоКлетки(Entity who, BlockPos где, Vec3d до) {
      World мир = who.getWorld();
      Vec3d от = who.getEyePos();
      if (от.squaredDistanceTo(до) > (double)2304.0F) {
         return false;
      } else {
         Boolean заслонило = (Boolean)BlockView.raycast(от, до, ShapeContext.of(who), (тело, клетка) -> {
            if (клетка.equals(где)) {
               return Boolean.FALSE;
            } else {
               BlockState блок = мир.getBlockState(клетка);
               if (сквозной(блок)) {
                  return null;
               } else {
                  return блок.getCameraCollisionShape(мир, клетка, тело).raycast(от, до, клетка) != null ? Boolean.TRUE : null;
               }
            }
         }, (тело) -> Boolean.FALSE);
         return !заслонило;
      }
   }

   static Примета примета(BlockState state) {
      if (state.isIn(BlockTags.field_15503)) {
         return Sights.Примета.ЛИСТВА;
      } else if (state.isOf(Blocks.field_10382)) {
         return Sights.Примета.ВОДА;
      } else if (state.getLuminance() >= 10) {
         return Sights.Примета.СВЕТ;
      } else if (!state.isIn(BlockTags.field_15480) && !state.isIn(BlockTags.field_20338) && !state.isOf(Blocks.field_10559) && !state.isOf(Blocks.field_10251)) {
         if (руда(state)) {
            return Sights.Примета.РУДА;
         } else {
            return curious(state) ? Sights.Примета.ВЕЩЬ : null;
         }
      } else {
         return Sights.Примета.ЦВЕТОК;
      }
   }

   private static boolean руда(BlockState state) {
      return state.isIn(BlockTags.field_29193) || state.isIn(BlockTags.field_28988) || state.isIn(BlockTags.field_29195) || state.isIn(BlockTags.field_23062) || state.isIn(BlockTags.field_28990) || state.isIn(BlockTags.field_28991) || state.isIn(BlockTags.field_28989) || state.isIn(BlockTags.field_29194) || state.isOf(Blocks.field_10213) || state.isOf(Blocks.field_22109);
   }

   static List<Приметное> приметное(World level, Entity who, int radius, int height, Random жребий) {
      Примета[] все = Sights.Примета.values();
      List<List<Приметное>> по = new ArrayList();
      int[] всего = new int[все.length];

      for(int i = 0; i < все.length; ++i) {
         по.add(new ArrayList());
      }

      BlockPos centre = who.getBlockPos();
      int minX = centre.getX() - radius;
      int maxX = centre.getX() + radius;
      int minZ = centre.getZ() - radius;
      int maxZ = centre.getZ() + radius;
      int minY = Math.max(level.getBottomY(), centre.getY() - height);
      int maxY = Math.min(level.getTopY() - 1, centre.getY() + height);

      for(int cx = minX >> 4; cx <= maxX >> 4; ++cx) {
         for(int cz = minZ >> 4; cz <= maxZ >> 4; ++cz) {
            WorldChunk chunk = level.getChunkManager().getWorldChunk(cx, cz);
            if (chunk != null) {
               for(int sy = minY >> 4; sy <= maxY >> 4; ++sy) {
                  int index = chunk.sectionCoordToIndex(sy);
                  if (index >= 0 && index < chunk.getSectionArray().length) {
                     ChunkSection section = chunk.getSection(index);
                     if (!section.isEmpty() && section.hasAny((state) -> примета(state) != null)) {
                        int x0 = Math.max(minX, ChunkSectionPos.getBlockCoord(cx));
                        int x1 = Math.min(maxX, ChunkSectionPos.getBlockCoord(cx) + 15);
                        int y0 = Math.max(minY, ChunkSectionPos.getBlockCoord(sy));
                        int y1 = Math.min(maxY, ChunkSectionPos.getBlockCoord(sy) + 15);
                        int z0 = Math.max(minZ, ChunkSectionPos.getBlockCoord(cz));
                        int z1 = Math.min(maxZ, ChunkSectionPos.getBlockCoord(cz) + 15);

                        for(int y = y0; y <= y1; ++y) {
                           for(int x = x0; x <= x1; ++x) {
                              for(int z = z0; z <= z1; ++z) {
                                 Примета вид = примета(section.getBlockState(x & 15, y & 15, z & 15));
                                 if (вид != null) {
                                    int i = вид.ordinal();
                                    List<Приметное> взяли = (List)по.get(i);
                                    Приметное это = new Приметное(вид, new BlockPos(x, y, z));
                                    int var10002 = всего[i]++;
                                    if (взяли.size() < 12) {
                                       взяли.add(это);
                                    } else {
                                       int куда = жребий.nextInt(всего[i]);
                                       if (куда < 12) {
                                          взяли.set(куда, это);
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      List<Приметное> вышло = new ArrayList();

      for(List<Приметное> взяли : по) {
         вышло.addAll(взяли);
      }

      return вышло;
   }

   static boolean сквозной(BlockState блок) {
      Block b = блок.getBlock();
      return b instanceof TransparentBlock || b instanceof PaneBlock || b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof WallBlock;
   }

   static List<Thing> around(World level, Entity who, int radius, int height) {
      List<Thing> found = new ArrayList();
      BlockPos centre = who.getBlockPos();
      Box box = (new Box(centre)).expand((double)radius, (double)height, (double)radius);

      for(MobEntity живой : level.getEntitiesByClass(MobEntity.class, box, (кто) -> живое(кто) && !Lines.издалека(кто))) {
         found.add(new Thing(живой.getType().getName().getString(), (BlockPos)null, живой));
      }

      int minX = centre.getX() - radius;
      int maxX = centre.getX() + radius;
      int minZ = centre.getZ() - radius;
      int maxZ = centre.getZ() + radius;
      int minY = Math.max(level.getBottomY(), centre.getY() - height);
      int maxY = Math.min(level.getTopY() - 1, centre.getY() + height);

      for(int cx = minX >> 4; cx <= maxX >> 4; ++cx) {
         for(int cz = minZ >> 4; cz <= maxZ >> 4; ++cz) {
            WorldChunk chunk = level.getChunkManager().getWorldChunk(cx, cz);
            if (chunk != null) {
               for(int sy = minY >> 4; sy <= maxY >> 4; ++sy) {
                  int index = chunk.sectionCoordToIndex(sy);
                  if (index >= 0 && index < chunk.getSectionArray().length) {
                     ChunkSection section = chunk.getSection(index);
                     if (!section.isEmpty() && section.hasAny(Sights::curious) && scan(section, found, Math.max(minX, ChunkSectionPos.getBlockCoord(cx)), Math.min(maxX, ChunkSectionPos.getBlockCoord(cx) + 15), Math.max(minY, ChunkSectionPos.getBlockCoord(sy)), Math.min(maxY, ChunkSectionPos.getBlockCoord(sy) + 15), Math.max(minZ, ChunkSectionPos.getBlockCoord(cz)), Math.min(maxZ, ChunkSectionPos.getBlockCoord(cz) + 15))) {
                        return found;
                     }
                  }
               }
            }
         }
      }

      return found;
   }

   private static boolean scan(ChunkSection section, List<Thing> found, int x0, int x1, int y0, int y1, int z0, int z1) {
      for(int y = y0; y <= y1; ++y) {
         for(int x = x0; x <= x1; ++x) {
            for(int z = z0; z <= z1; ++z) {
               BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
               if (curious(state)) {
                  found.add(new Thing(state.getBlock().getName().getString(), new BlockPos(x, y, z), (Entity)null));
                  if (found.size() >= 256) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   static boolean curious(BlockState state) {
      Block block = state.getBlock();
      if (!(block instanceof AbstractChestBlock) && !(block instanceof AbstractFurnaceBlock) && !(block instanceof CraftingTableBlock) && !(block instanceof AbstractTorchBlock)) {
         if (block instanceof BedBlock) {
            return state.get(BedBlock.PART) == BedPart.field_12560;
         } else if (block instanceof DoorBlock) {
            return state.get(DoorBlock.HALF) == DoubleBlockHalf.field_12607;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   static record Thing(String what, BlockPos cell, Entity animal) {
      Vec3d point() {
         return this.animal != null ? this.animal.getEyePos() : Vec3d.ofCenter(this.cell);
      }

      BlockPos where() {
         return this.animal != null ? this.animal.getBlockPos() : this.cell;
      }

      Object key() {
         return this.animal != null ? this.animal.getUuid() : this.cell;
      }

      boolean still(Entity who, double reach) {
         return this.animal == null || this.animal.isAlive() && !this.animal.isRemoved() && (double)this.animal.distanceTo(who) <= reach;
      }
   }

   static enum Примета {
      СВЕТ("на свет"),
      ЦВЕТОК("на цветок"),
      РУДА("на руду"),
      ВЕЩЬ("на вещь"),
      ЛИСТВА("на листву"),
      ВОДА("на воду");

      final String словами;

      private Примета(String словами) {
         this.словами = словами;
      }

      // $FF: synthetic method
      private static Примета[] $values() {
         return new Примета[]{СВЕТ, ЦВЕТОК, РУДА, ВЕЩЬ, ЛИСТВА, ВОДА};
      }
   }

   static record Приметное(Примета вид, BlockPos где) {
   }
}
