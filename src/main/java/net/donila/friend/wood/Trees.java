package net.donila.friend.wood;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;

public final class Trees {
   private static final int БРЁВЕН_МАКС = 400;
   private static final int ВБОК = 12;
   private static final int ЛИСТВЫ_МИН = 4;
   private static final int УЛЕЙ = 4;
   private static final int КРОНА = 6;

   private Trees() {
   }

   public static boolean бревно(BlockState s) {
      return s.isIn(BlockTags.field_15475);
   }

   public static boolean живаяЛиства(BlockState s) {
      return s.getBlock() instanceof LeavesBlock && s.contains(LeavesBlock.PERSISTENT) && !(Boolean)s.get(LeavesBlock.PERSISTENT);
   }

   public static Дерево разглядеть(ServerWorld мир, BlockPos бревно, StringBuilder почему) {
      return разглядеть(мир, бревно, почему, false);
   }

   public static Дерево разглядеть(ServerWorld мир, BlockPos бревно, StringBuilder почему, boolean начатое) {
      BlockState первое = мир.getBlockState(бревно);
      if (!бревно(первое)) {
         return отказ(почему, "не бревно");
      } else {
         Block порода = первое.getBlock();
         LongOpenHashSet видел = new LongOpenHashSet();
         ArrayDeque<BlockPos> очередь = new ArrayDeque();
         List<BlockPos> брёвна = new ArrayList();
         очередь.add(бревно.toImmutable());
         видел.add(бревно.asLong());

         while(!очередь.isEmpty()) {
            BlockPos б = (BlockPos)очередь.poll();
            брёвна.add(б);
            if (брёвна.size() > 400) {
               return отказ(почему, "брёвен больше 400 — не дерево");
            }

            for(int dx = -1; dx <= 1; ++dx) {
               for(int dy = -1; dy <= 1; ++dy) {
                  for(int dz = -1; dz <= 1; ++dz) {
                     BlockPos с = б.method_10069(dx, dy, dz);
                     if (Math.abs(с.getX() - бревно.getX()) <= 12 && Math.abs(с.getZ() - бревно.getZ()) <= 12 && видел.add(с.asLong()) && мир.canSetBlock(с) && мир.getBlockState(с).isOf(порода)) {
                        очередь.add(с);
                     }
                  }
               }
            }
         }

         брёвна.sort(Comparator.comparingInt((бx) -> бx.getY()).thenComparingInt((бx) -> бx.getX()).thenComparingInt((бx) -> бx.getZ()));
         BlockPos низ = (BlockPos)брёвна.get(0);
         BlockState под = мир.getBlockState(низ.method_10074());
         boolean висит = под.isAir() || под.getBlock() instanceof FluidBlock;
         Placed отметки = Placed.of(мир);
         boolean твоё = false;
         int листвы = 0;

         for(BlockPos б : брёвна) {
            if (отметки.есть(б)) {
               return отказ(почему, "бревно поставил игрок: " + б.toShortString());
            }

            твоё |= отметки.выросло(б);

            for(Direction к : Direction.values()) {
               BlockPos с = б.method_10093(к);
               if (отметки.есть(с) && !мир.getBlockState(с).isIn(BlockTags.field_15462) && !факел(мир.getBlockState(с))) {
                  return отказ(почему, "к дереву прижат блок игрока: " + с.toShortString());
               }

               if (живаяЛиства(мир.getBlockState(с))) {
                  ++листвы;
               }
            }
         }

         if (листвы < 4 && !начатое) {
            return отказ(почему, висит ? "ствол не на земле, живой листвы " + листвы + " — остатки" : "живой листвы у брёвен " + листвы + " — не дерево");
         } else {
            BlockPos наКроне = твоёНаКроне(мир, отметки, брёвна);
            if (наКроне != null) {
               return отказ(почему, "на кроне твоя постройка: " + наКроне.toShortString());
            } else if (вПостройке(мир, брёвна) && касаетсяПостройки(мир, брёвна)) {
               return отказ(почему, "в постройке игры");
            } else if (улейРядом(мир, брёвна)) {
               return отказ(почему, "рядом улей");
            } else {
               boolean гигант = false;

               for(BlockPos б : брёвна) {
                  if (б.getY() > низ.getY() + 3) {
                     break;
                  }

                  if (мир.getBlockState(б.east()).isOf(порода) && мир.getBlockState(б.south()).isOf(порода) && мир.getBlockState(б.east().south()).isOf(порода)) {
                     гигант = true;
                     низ = б;
                     break;
                  }
               }

               return new Дерево(низ, порода, List.copyOf(брёвна), гигант, твоё);
            }
         }
      }
   }

   private static BlockPos твоёНаКроне(ServerWorld мир, Placed отметки, List<BlockPos> брёвна) {
      int x0 = Integer.MAX_VALUE;
      int y0 = Integer.MAX_VALUE;
      int z0 = Integer.MAX_VALUE;
      int x1 = Integer.MIN_VALUE;
      int y1 = Integer.MIN_VALUE;
      int z1 = Integer.MIN_VALUE;
      LongOpenHashSet свои = new LongOpenHashSet();

      for(BlockPos б : брёвна) {
         x0 = Math.min(x0, б.getX());
         y0 = Math.min(y0, б.getY());
         z0 = Math.min(z0, б.getZ());
         x1 = Math.max(x1, б.getX());
         y1 = Math.max(y1, б.getY());
         z1 = Math.max(z1, б.getZ());
         свои.add(б.asLong());
      }

      int д = 7;
      BlockPos центр = new BlockPos((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
      int радиус = Math.max(Math.max(x1 - x0, y1 - y0), z1 - z0) / 2 + д + 1;

      for(long к : отметки.рядом(центр, радиус)) {
         BlockPos твоё = BlockPos.fromLong(к);
         if (твоё.getX() >= x0 - д && твоё.getX() <= x1 + д && твоё.getY() >= y0 - д && твоё.getY() <= y1 + д && твоё.getZ() >= z0 - д && твоё.getZ() <= z1 + д) {
            BlockState s = мир.getBlockState(твоё);
            if (!s.isAir() && !s.isIn(BlockTags.field_15462) && !факел(s)) {
               for(Direction сторона : Direction.values()) {
                  BlockPos с = твоё.method_10093(сторона);
                  if (!отметки.есть(с) && живаяЛиства(мир.getBlockState(с)) && держится(мир, с, свои)) {
                     return твоё;
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean держится(ServerWorld мир, BlockPos лист, LongOpenHashSet свои) {
      LongOpenHashSet видел = new LongOpenHashSet();
      ArrayDeque<BlockPos> очередь = new ArrayDeque();
      ArrayDeque<Integer> шаги = new ArrayDeque();
      видел.add(лист.asLong());
      очередь.add(лист);
      шаги.add(0);

      while(!очередь.isEmpty()) {
         BlockPos б = (BlockPos)очередь.poll();
         int шаг = (Integer)шаги.poll();

         for(Direction сторона : Direction.values()) {
            BlockPos с = б.method_10093(сторона);
            if (свои.contains(с.asLong())) {
               return true;
            }

            if (шаг + 1 < 6 && видел.add(с.asLong()) && мир.canSetBlock(с) && мир.getBlockState(с).getBlock() instanceof LeavesBlock) {
               очередь.add(с);
               шаги.add(шаг + 1);
            }
         }
      }

      return false;
   }

   private static Дерево отказ(StringBuilder почему, String что) {
      if (почему != null) {
         почему.setLength(0);
         почему.append(что);
      }

      return null;
   }

   private static boolean вПостройке(ServerWorld мир, List<BlockPos> брёвна) {
      for(BlockPos б : брёвна) {
         if (Structures.естьЧасть(мир, б)) {
            return true;
         }
      }

      return false;
   }

   private static boolean касаетсяПостройки(ServerWorld мир, List<BlockPos> брёвна) {
      for(BlockPos б : брёвна) {
         for(Direction к : Direction.values()) {
            if (стройка(мир.getBlockState(б.method_10093(к)))) {
               return true;
            }
         }
      }

      return false;
   }

   static boolean стройка(BlockState s) {
      return !s.isAir() && !s.isIn(BlockTags.field_15475) && !s.isIn(BlockTags.field_15503) && !s.isReplaceable() && !s.isIn(BlockTags.field_29822) && !s.isIn(BlockTags.field_15466) && !s.isIn(BlockTags.field_25806) && !s.isIn(BlockTags.field_15462) && !s.isIn(BlockTags.field_20339) && !s.isIn(BlockTags.field_20341) && s.getFluidState().isEmpty() && !s.isOf(Blocks.field_10255) && !s.isOf(Blocks.field_10362) && !s.isOf(Blocks.field_10194) && !s.isOf(Blocks.field_10491) && !s.isOf(Blocks.field_10295) && !s.isOf(Blocks.field_10597) && !s.isOf(Blocks.field_10302) && !s.isOf(Blocks.field_20421);
   }

   static boolean факел(BlockState s) {
      return s.isOf(Blocks.field_10336) || s.isOf(Blocks.field_10099) || s.isOf(Blocks.field_22092) || s.isOf(Blocks.field_22093);
   }

   private static boolean улейРядом(ServerWorld мир, List<BlockPos> брёвна) {
      BlockPos низ = (BlockPos)брёвна.get(0);
      BlockPos верх = (BlockPos)брёвна.get(брёвна.size() - 1);
      int x0 = Integer.MAX_VALUE;
      int x1 = Integer.MIN_VALUE;
      int z0 = Integer.MAX_VALUE;
      int z1 = Integer.MIN_VALUE;

      for(BlockPos б : брёвна) {
         x0 = Math.min(x0, б.getX());
         x1 = Math.max(x1, б.getX());
         z0 = Math.min(z0, б.getZ());
         z1 = Math.max(z1, б.getZ());
      }

      for(BlockPos с : BlockPos.iterate(x0 - 4 - 2, низ.getY() - 1, z0 - 4 - 2, x1 + 4 + 2, верх.getY() + 4, z1 + 4 + 2)) {
         if (мир.canSetBlock(с) && мир.getBlockState(с).isIn(BlockTags.field_20340)) {
            return true;
         }
      }

      return false;
   }

   public static record Дерево(BlockPos низ, Block порода, List<BlockPos> брёвна, boolean гигант, boolean твоё) {
      public int осталось(ServerWorld мир) {
         int n = 0;

         for(BlockPos б : this.брёвна) {
            if (мир.getBlockState(б).isOf(this.порода)) {
               ++n;
            }
         }

         return n;
      }

      public Box рамка() {
         Box р = new Box(this.низ);

         for(BlockPos б : this.брёвна) {
            р = р.union(new Box(б));
         }

         return р.expand((double)4.0F, (double)3.0F, (double)4.0F);
      }
   }

   public static final class Поиск {
      static final int ЗА_ТИК = 12;
      private final BlockPos центр;
      private final int радиус;
      private final List<ChunkPos> куски = new ArrayList();
      private int следующий;
      private final LongOpenHashSet стволы = new LongOpenHashSet();
      private final List<Дерево> найдено = new ArrayList();
      private final Map<String, Integer> негодные = new TreeMap();

      public Поиск(BlockPos центр, int радиус) {
         this.центр = центр.toImmutable();
         this.радиус = радиус;
         int к = (радиус >> 4) + 1;
         ChunkPos середина = new ChunkPos(центр);

         for(int dx = -к; dx <= к; ++dx) {
            for(int dz = -к; dz <= к; ++dz) {
               this.куски.add(new ChunkPos(середина.x + dx, середина.z + dz));
            }
         }

         this.куски.sort(Comparator.comparingDouble((ч) -> Math.hypot((double)(ч.getCenterX() - центр.getX()), (double)(ч.getCenterZ() - центр.getZ()))));
      }

      public boolean шаг(ServerWorld мир) {
         for(int n = 0; n < 12 && this.следующий < this.куски.size(); ++n) {
            this.кусок(мир, (ChunkPos)this.куски.get(this.следующий++));
         }

         return this.готов();
      }

      public boolean готов() {
         return this.следующий >= this.куски.size();
      }

      public List<Дерево> найдено() {
         return this.найдено;
      }

      public String негодные() {
         return this.негодные.toString();
      }

      private void кусок(ServerWorld мир, ChunkPos ч) {
         WorldChunk кусок = мир.method_14178().getWorldChunk(ч.x, ч.z);
         if (кусок != null) {
            ChunkSection[] секции = кусок.getSectionArray();

            for(int i = 0; i < секции.length; ++i) {
               ChunkSection секция = секции[i];
               if (секция != null && !секция.isEmpty() && секция.hasAny(Trees::бревно)) {
                  int y0 = ChunkSectionPos.getBlockCoord(кусок.sectionIndexToCoord(i));

                  for(int y = 0; y < 16; ++y) {
                     for(int z = 0; z < 16; ++z) {
                        for(int x = 0; x < 16; ++x) {
                           BlockState s = секция.getBlockState(x, y, z);
                           if (Trees.бревно(s)) {
                              BlockPos где = new BlockPos(ч.getStartX() + x, y0 + y, ч.getStartZ() + z);
                              if (!(Math.hypot((double)(где.getX() - this.центр.getX()), (double)(где.getZ() - this.центр.getZ())) > (double)this.радиус) && !мир.getBlockState(где.method_10074()).isOf(s.getBlock())) {
                                 this.ствол(мир, где);
                              }
                           }
                        }
                     }
                  }
               }
            }

         }
      }

      private void ствол(ServerWorld мир, BlockPos где) {
         if (!this.стволы.contains(где.asLong())) {
            StringBuilder почему = new StringBuilder();
            Дерево д = Trees.разглядеть(мир, где, почему);
            if (д == null) {
               this.стволы.add(где.asLong());
               this.негодные.merge(почему.toString().replaceAll(":.*$", ""), 1, Integer::sum);
            } else {
               for(BlockPos б : д.брёвна()) {
                  if (!мир.getBlockState(б.method_10074()).isOf(д.порода())) {
                     this.стволы.add(б.asLong());
                  }
               }

               this.найдено.add(д);
            }
         }
      }
   }
}
