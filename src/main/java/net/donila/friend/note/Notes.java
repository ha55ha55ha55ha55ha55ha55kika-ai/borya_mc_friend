package net.donila.friend.note;

import net.minecraft.nbt.NbtCompound;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class Notes {
   private final Map<String, Boolean> flags = new HashMap();
   private final Map<String, Long> marks = new HashMap();
   private final Map<String, Integer> counters = new HashMap();

   public boolean flag(String name) {
      return Boolean.TRUE.equals(this.flags.get(name));
   }

   public void flag(String name, boolean on) {
      if (on) {
         this.flags.put(name, true);
      } else {
         this.flags.remove(name);
      }

   }

   public boolean mark(String name, long now) {
      Long until = (Long)this.marks.get(name);
      if (until == null) {
         return false;
      } else if (now > until) {
         this.marks.remove(name);
         return false;
      } else {
         return true;
      }
   }

   public void mark(String name, double seconds, long now) {
      if (seconds <= (double)0.0F) {
         this.marks.remove(name);
      } else {
         this.marks.put(name, now + Math.round(seconds * (double)20.0F));
      }
   }

   public int count(String name) {
      return (Integer)this.counters.getOrDefault(name, 0);
   }

   public void bump(String name) {
      this.counters.merge(name, 1, Integer::sum);
   }

   public void reset(String name) {
      this.counters.remove(name);
   }

   public void resetAll() {
      this.counters.clear();
   }

   public void tidy(long now) {
      Iterator<Map.Entry<String, Long>> walk = this.marks.entrySet().iterator();

      while(walk.hasNext()) {
         if (now > (Long)((Map.Entry)walk.next()).getValue()) {
            walk.remove();
         }
      }

   }

   public String say() {
      return String.format("флагов %d, меток %d, счётчиков %d", this.flags.size(), this.marks.size(), this.counters.size());
   }

   public void save(NbtCompound tag) {
      NbtCompound mine = new NbtCompound();

      for(Map.Entry<String, Boolean> one : this.flags.entrySet()) {
         if (Boolean.TRUE.equals(one.getValue())) {
            mine.putBoolean((String)one.getKey(), true);
         }
      }

      tag.put("Заметки", mine);
   }

   public void load(NbtCompound tag) {
      this.flags.clear();
      this.marks.clear();
      this.counters.clear();
      if (tag.contains("Заметки")) {
         NbtCompound mine = tag.getCompound("Заметки");

         for(String name : mine.getKeys()) {
            if (mine.getBoolean(name)) {
               this.flags.put(name, true);
            }
         }

      }
   }
}
