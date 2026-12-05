package net.donila.friend.move;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

public final class Heat implements Hazard {
   public static final int REACH = 3;
   public static final int MARGIN = 5;
   public static final int COLD = 6;
   private static final int AHEAD_TICKS = 60;
   private static final double[] TOLL = new double[]{(double)100.0F, (double)20.0F, (double)8.0F, (double)3.0F};
   public static final Heat NONE = new Heat((BlockView)null, (Sections)null, false);
   private static final Predicate<BlockState> HOT = Heat::hot;
   private static final byte[] COLD_FIELD = new byte[0];
   private static final long[] NOTHING = new long[0];
   private final BlockView level;
   private final Sections sections;
   private final int dropOff;
   private final int steps;
   private final Map<Long, long[]> sources = new HashMap();
   private final Set<Long> future = new HashSet();
   private final Map<Long, byte[]> fields = new HashMap();

   private Heat(BlockView level, Sections sections, boolean ultraWarm) {
      this.level = level;
      this.sections = sections;
      this.dropOff = ultraWarm ? 1 : 2;
      this.steps = Math.max(1, 60 / (ultraWarm ? 10 : 30));
   }

   public static Heat of(BlockView level) {
      if (level instanceof Snapshot snapshot) {
         Objects.requireNonNull(snapshot);
         return new Heat(level, snapshot::section, snapshot.ultraWarm());
      } else {
         if (level instanceof World live) {
            if (!live.isClient()) {
               return new Heat(level, (x, y, z) -> section(live, x, y, z), live.getDimension().comp_644());
            }
         }

         return NONE;
      }
   }

   private static ChunkSection section(World level, int sectionX, int sectionY, int sectionZ) {
      Chunk chunk = level.getChunkManager().getWorldChunk(sectionX, sectionZ, false);
      if (!(chunk instanceof WorldChunk full)) {
         return null;
      } else {
         ChunkSection[] all = full.getSectionArray();
         int index = full.sectionCoordToIndex(sectionY);
         if (index >= 0 && index < all.length) {
            ChunkSection section = all[index];
            return section != null && !section.isEmpty() ? section : null;
         } else {
            return null;
         }
      }
   }

   private static boolean hot(BlockState state) {
      return state.getFluidState().isIn(FluidTags.field_15518) || state.isOf(Blocks.field_10036) || state.isOf(Blocks.field_22089);
   }

   public int at(BlockPos pos) {
      if (this.sections == null) {
         return 6;
      } else {
         byte[] field = this.field(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
         return field == COLD_FIELD ? 6 : field[index(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15)];
      }
   }

   public int body(BlockPos feet) {
      return Math.min(this.at(feet), this.at(feet.up()));
   }

   public double toll(BlockPos feet, double walkCost) {
      int heat = this.body(feet);
      return heat > 3 ? (double)0.0F : TOLL[heat] * walkCost;
   }

   private static int index(int x, int y, int z) {
      return y << 8 | z << 4 | x;
   }

   private byte[] field(int sectionX, int sectionY, int sectionZ) {
      long key = ChunkSectionPos.asLong(sectionX, sectionY, sectionZ);
      byte[] known = (byte[])this.fields.get(key);
      if (known != null) {
         return known;
      } else {
         int pad = 6;
         int size = 16 + 2 * pad;
         int baseX = (sectionX << 4) - pad;
         int baseY = (sectionY << 4) - pad;
         int baseZ = (sectionZ << 4) - pad;
         byte[] far = null;
         byte[] open = null;
         IntArrayList[] wave = null;

         for(int dx = -1; dx <= 1; ++dx) {
            for(int dy = -1; dy <= 1; ++dy) {
               for(int dz = -1; dz <= 1; ++dz) {
                  for(long packed : this.sources(sectionX + dx, sectionY + dy, sectionZ + dz)) {
                     int x = BlockPos.unpackLongX(packed) - baseX;
                     int y = BlockPos.unpackLongY(packed) - baseY;
                     int z = BlockPos.unpackLongZ(packed) - baseZ;
                     if (x >= 0 && y >= 0 && z >= 0 && x < size && y < size && z < size) {
                        if (far == null) {
                           far = new byte[size * size * size];
                           open = new byte[far.length];
                           Arrays.fill(far, (byte)6);
                           wave = new IntArrayList[6];

                           for(int i = 0; i <= 5; ++i) {
                              wave[i] = new IntArrayList();
                           }
                        }

                        int start = this.future.contains(packed) ? 1 : 0;
                        int i = (y * size + z) * size + x;
                        if (start < far[i]) {
                           far[i] = (byte)start;
                           wave[start].add(i);
                        }
                     }
                  }
               }
            }
         }

         if (far == null) {
            this.fields.put(key, COLD_FIELD);
            return COLD_FIELD;
         } else {
            BlockPos.Mutable cell = new BlockPos.Mutable();

            for(int level = 0; level < 5; ++level) {
               IntArrayList now = wave[level];

               for(int k = 0; k < now.size(); ++k) {
                  int i = now.getInt(k);
                  if (far[i] == level) {
                     int x = i % size;
                     int z = i / size % size;
                     int y = i / (size * size);

                     for(int ox = -1; ox <= 1; ++ox) {
                        for(int oy = -1; oy <= 1; ++oy) {
                           for(int oz = -1; oz <= 1; ++oz) {
                              int nx = x + ox;
                              int ny = y + oy;
                              int nz = z + oz;
                              if (nx >= 0 && ny >= 0 && nz >= 0 && nx < size && ny < size && nz < size) {
                                 int n = (ny * size + nz) * size + nx;
                                 if (far[n] > level + 1) {
                                    if (open[n] == 0) {
                                       cell.set(baseX + nx, baseY + ny, baseZ + nz);
                                       BlockState state = this.level.getBlockState(cell);
                                       open[n] = (byte)(state.getCollisionShape(this.level, cell).isEmpty() ? 1 : 2);
                                    }

                                    if (open[n] == 1) {
                                       far[n] = (byte)(level + 1);
                                       wave[level + 1].add(n);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }

            byte[] field = null;

            for(int y = 0; y < 16; ++y) {
               for(int z = 0; z < 16; ++z) {
                  for(int x = 0; x < 16; ++x) {
                     byte heat = far[((y + pad) * size + z + pad) * size + x + pad];
                     if (heat < 6) {
                        if (field == null) {
                           field = new byte[4096];
                           Arrays.fill(field, (byte)6);
                        }

                        field[index(x, y, z)] = heat;
                     }
                  }
               }
            }

            byte[] made = field == null ? COLD_FIELD : field;
            this.fields.put(key, made);
            return made;
         }
      }
   }

   private long[] sources(int sectionX, int sectionY, int sectionZ) {
      long key = ChunkSectionPos.asLong(sectionX, sectionY, sectionZ);
      long[] known = (long[])this.sources.get(key);
      if (known != null) {
         return known;
      } else {
         ChunkSection section = this.sections.at(sectionX, sectionY, sectionZ);
         if (section != null && section.hasAny(HOT)) {
            LongArrayList found = new LongArrayList();
            List<Flow> flows = new ArrayList();
            int baseX = sectionX << 4;
            int baseY = sectionY << 4;
            int baseZ = sectionZ << 4;
            BlockPos.Mutable cell = new BlockPos.Mutable();

            for(int y = 0; y < 16; ++y) {
               for(int z = 0; z < 16; ++z) {
                  for(int x = 0; x < 16; ++x) {
                     BlockState state = section.getBlockState(x, y, z);
                     if (hot(state)) {
                        cell.set(baseX + x, baseY + y, baseZ + z);
                        FluidState fluid = state.getFluidState();
                        if (!fluid.isIn(FluidTags.field_15518)) {
                           found.add(cell.asLong());
                        } else if (!this.buried(cell)) {
                           found.add(cell.asLong());
                           flows.add(new Flow(cell.toImmutable(), fluid.isStill() ? 8 : fluid.getLevel(), fluid.isStill()));
                        }
                     }
                  }
               }
            }

            this.spread(flows, found);
            long[] made = found.toLongArray();
            this.sources.put(key, made);
            return made;
         } else {
            this.sources.put(key, NOTHING);
            return NOTHING;
         }
      }
   }

   private boolean buried(BlockPos cell) {
      for(Direction side : Direction.values()) {
         if (!this.level.getFluidState(cell.method_10093(side)).isIn(FluidTags.field_15518)) {
            return false;
         }
      }

      return true;
   }

   private void spread(List<Flow> flows, LongArrayList found) {
      Set<Long> seen = new HashSet();
      List<Flow> frontier = flows;

      for(int step = 0; step < this.steps && !frontier.isEmpty(); ++step) {
         List<Flow> next = new ArrayList();

         for(Flow flow : frontier) {
            BlockPos below = flow.pos().method_10074();
            boolean falls = this.holds(below);
            if (falls) {
               this.reach(below, 8, seen, found, next);
            }

            if (!falls || flow.source()) {
               int left = flow.amount() - this.dropOff;
               if (left > 0) {
                  for(Direction side : Type.field_11062) {
                     BlockPos aside = flow.pos().method_10093(side);
                     if (this.holds(aside)) {
                        this.reach(aside, left, seen, found, next);
                     }
                  }
               }
            }
         }

         frontier = next;
      }

   }

   private void reach(BlockPos pos, int amount, Set<Long> seen, LongArrayList found, List<Flow> next) {
      long packed = pos.asLong();
      if (seen.add(packed)) {
         found.add(packed);
         this.future.add(packed);
         next.add(new Flow(pos, amount, false));
      }
   }

   private boolean holds(BlockPos pos) {
      BlockState state = this.level.getBlockState(pos);
      return !state.getFluidState().isEmpty() ? false : state.canBucketPlace(Fluids.LAVA);
   }

   private static record Flow(BlockPos pos, int amount, boolean source) {
   }

   @FunctionalInterface
   private interface Sections {
      ChunkSection at(int var1, int var2, int var3);
   }
}
