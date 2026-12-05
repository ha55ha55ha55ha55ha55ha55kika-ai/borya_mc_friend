package net.donila.friend.place;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class Book extends PersistentState {
   private static final String FILE = "mcfriend_места";
   private static final PersistentState.Type<Book> FACTORY;
   public static final long FRESH = 6000L;
   public static final int LIMIT = 2000;
   private final Map<BlockPos, Note> notes = new HashMap();
   private long tidied = Long.MIN_VALUE;
   private static final long TIDY_EVERY = 20L;

   public static Book of(ServerWorld level) {
      return (Book)level.getPersistentStateManager().getOrCreate(FACTORY, "mcfriend_места");
   }

   public NbtCompound writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
      this.save(tag);
      return tag;
   }

   public void own(BlockPos where, Whose whose) {
      if (whose == Book.Whose.UNKNOWN) {
         Note note = (Note)this.notes.get(where);
         if (note != null) {
            note.whose = Book.Whose.UNKNOWN;
            if (note.empty()) {
               this.notes.remove(where);
            }
         }

      } else {
         this.at(where).whose = whose;
         this.markDirty();
      }
   }

   public BlockPos nearestOwn(BlockPos from, double radius, Predicate<BlockPos> fits) {
      BlockPos best = null;
      double closest = radius * radius;

      for(Map.Entry<BlockPos, Note> one : this.notes.entrySet()) {
         if (((Note)one.getValue()).whose == Book.Whose.OWN) {
            double away = ((BlockPos)one.getKey()).getSquaredDistance(from);
            if (!(away > closest) && (fits == null || fits.test((BlockPos)one.getKey()))) {
               closest = away;
               best = (BlockPos)one.getKey();
            }
         }
      }

      return best;
   }

   public Whose whose(BlockPos where) {
      Note note = (Note)this.notes.get(where);
      return note == null ? Book.Whose.UNKNOWN : note.whose;
   }

   public void looked(BlockPos where, Set<String> found, long now) {
      Note note = this.at(where);
      note.lookedAt = now;
      note.found = found != null && !found.isEmpty() ? Set.copyOf(found) : Set.of();
      this.maybeTidy(now);
   }

   public long since(BlockPos where, long now) {
      Note note = (Note)this.notes.get(where);
      return note != null && note.lookedAt >= 0L && now - note.lookedAt <= 6000L ? now - note.lookedAt : -1L;
   }

   public boolean found(BlockPos where, String mark, long now) {
      return this.since(where, now) < 0L ? false : ((Note)this.notes.get(where)).found.contains(mark);
   }

   public BlockPos nearest(BlockPos from, String mark, long now) {
      BlockPos best = null;
      double closest = Double.MAX_VALUE;

      for(Map.Entry<BlockPos, Note> one : this.notes.entrySet()) {
         if (((Note)one.getValue()).found.contains(mark) && this.since((BlockPos)one.getKey(), now) >= 0L) {
            double away = ((BlockPos)one.getKey()).getSquaredDistance(from);
            if (away < closest) {
               closest = away;
               best = (BlockPos)one.getKey();
            }
         }
      }

      return best;
   }

   private void maybeTidy(long now) {
      if (this.notes.size() > 2000 || now - this.tidied >= 20L) {
         this.tidy(now);
      }

   }

   public void tidy(long now) {
      this.tidied = now;
      Iterator<Map.Entry<BlockPos, Note>> walk = this.notes.entrySet().iterator();
      int shortOnes = 0;

      while(walk.hasNext()) {
         Note note = (Note)((Map.Entry)walk.next()).getValue();
         if (note.lookedAt >= 0L && now - note.lookedAt > 6000L) {
            note.lookedAt = -1L;
            note.found = Set.of();
         }

         if (note.empty()) {
            walk.remove();
         } else if (note.lookedAt >= 0L) {
            ++shortOnes;
         }
      }

      if (shortOnes > 2000) {
         this.notes.entrySet().stream().filter((one) -> ((Note)one.getValue()).lookedAt >= 0L).sorted((a, b) -> Long.compare(((Note)a.getValue()).lookedAt, ((Note)b.getValue()).lookedAt)).limit((long)(shortOnes - 2000)).toList().forEach((one) -> {
            ((Note)one.getValue()).lookedAt = -1L;
            ((Note)one.getValue()).found = Set.of();
            if (((Note)one.getValue()).empty()) {
               this.notes.remove(one.getKey());
            }

         });
      }
   }

   public int size() {
      return this.notes.size();
   }

   public void save(NbtCompound tag) {
      NbtList list = new NbtList();

      for(Map.Entry<BlockPos, Note> one : this.notes.entrySet()) {
         if (((Note)one.getValue()).whose != Book.Whose.UNKNOWN) {
            NbtCompound note = new NbtCompound();
            note.putInt("х", ((BlockPos)one.getKey()).getX());
            note.putInt("у", ((BlockPos)one.getKey()).getY());
            note.putInt("з", ((BlockPos)one.getKey()).getZ());
            note.putString("чьё", ((Note)one.getValue()).whose.name());
            list.add(note);
         }
      }

      tag.put("Места", list);
   }

   public void load(NbtCompound tag) {
      this.notes.clear();
      NbtList list = tag.getList("Места", 10);

      for(int i = 0; i < list.size(); ++i) {
         NbtCompound note = list.getCompound(i);

         Whose whose;
         try {
            whose = Book.Whose.valueOf(note.getString("чьё"));
         } catch (IllegalArgumentException var7) {
            continue;
         }

         this.at(new BlockPos(note.getInt("х"), note.getInt("у"), note.getInt("з"))).whose = whose;
      }

   }

   private Note at(BlockPos where) {
      return (Note)this.notes.computeIfAbsent(where.toImmutable(), (any) -> new Note());
   }

   public String say(BlockPos where, long now) {
      Note note = (Note)this.notes.get(where);
      if (note == null) {
         return "ничего не знаю";
      } else {
         StringBuilder out = new StringBuilder();
         String var10001;
         switch (note.whose.ordinal()) {
            case 0 -> var10001 = "твой";
            case 1 -> var10001 = "чужой";
            case 2 -> var10001 = "чей — не знаю";
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         out.append(var10001);
         long since = this.since(where, now);
         if (since < 0L) {
            return out.append(", не заглядывал").toString();
         } else {
            out.append(", заглядывал ").append(since / 20L).append(" с назад");
            if (!note.found.isEmpty()) {
               out.append(", видел: ").append(String.join(", ", new HashSet(note.found)));
            } else {
               out.append(", пусто");
            }

            return out.toString();
         }
      }
   }

   static {
      FACTORY = new PersistentState.Type(Book::new, (tag, lookup) -> {
         Book book = new Book();
         book.load(tag);
         return book;
      }, DataFixTypes.field_45079);
   }

   public static enum Whose {
      OWN,
      FOREIGN,
      UNKNOWN;

      // $FF: synthetic method
      private static Whose[] $values() {
         return new Whose[]{OWN, FOREIGN, UNKNOWN};
      }
   }

   private static final class Note {
      Whose whose;
      long lookedAt;
      Set<String> found;

      private Note() {
         this.whose = Book.Whose.UNKNOWN;
         this.lookedAt = -1L;
         this.found = Set.of();
      }

      boolean empty() {
         return this.whose == Book.Whose.UNKNOWN && this.lookedAt < 0L;
      }
   }
}
