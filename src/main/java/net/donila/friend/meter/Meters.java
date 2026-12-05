package net.donila.friend.meter;

import net.minecraft.nbt.NbtCompound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.nodes.built.Belts;

public final class Meters {
   public static final String СЫТОСТЬ = "сытость";
   public static final String ОТНОШЕНИЯ = "отношения";
   public static final String ВНИМАНИЕ = "желание внимания";
   public static final String ЭНЕРГИЯ = "энергия";
   private final Map<String, Meter> all = new LinkedHashMap();
   private final Map<String, Integer> wasLevel = new LinkedHashMap();

   private Meters() {
   }

   public static Meters forBorya(double satietyPerMinute, double attentionPerMinute) {
      return forBorya(satietyPerMinute, attentionPerMinute, (double)0.0F);
   }

   public static Meters forBorya(double satietyPerMinute, double attentionPerMinute, double energyPerMinute) {
      Meters meters = new Meters();
      meters.add(new Meter("сытость", (double)0.0F, (double)10.0F, (double)10.0F, satietyPerMinute, Belts.of("сытость")));
      meters.add(new Meter("отношения", (double)0.0F, (double)10.0F, (double)5.0F, (double)0.0F, Belts.of("отношения")));
      meters.add(new Meter("желание внимания", (double)0.0F, (double)10.0F, (double)0.0F, -attentionPerMinute, Belts.of("желание внимания")));
      meters.add(new Meter("энергия", (double)0.0F, (double)10.0F, (double)10.0F, energyPerMinute, new double[]{(double)1.0F, (double)3.0F, (double)5.0F}));
      return meters;
   }

   public void add(Meter meter) {
      this.all.put(meter.name(), meter);
      this.wasLevel.put(meter.name(), meter.level());
   }

   public Meter get(String name) {
      return (Meter)this.all.get(name);
   }

   public double value(String name) {
      Meter meter = (Meter)this.all.get(name);
      return meter == null ? (double)0.0F : meter.value();
   }

   public int level(String name) {
      Meter meter = (Meter)this.all.get(name);
      return meter == null ? -1 : meter.level();
   }

   public boolean set(String name, double to) {
      Meter meter = (Meter)this.all.get(name);
      if (meter == null) {
         return false;
      } else {
         meter.set(to);
         this.wasLevel.put(name, meter.level());
         return true;
      }
   }

   public Collection<Meter> all() {
      return this.all.values();
   }

   public List<Change> tick() {
      List<Change> changes = null;

      for(Meter meter : this.all.values()) {
         meter.drain();
         int now = meter.level();
         int was = (Integer)this.wasLevel.getOrDefault(meter.name(), now);
         if (now != was) {
            this.wasLevel.put(meter.name(), now);
            if (changes == null) {
               changes = new ArrayList(2);
            }

            changes.add(new Change(meter, was, now));
         }
      }

      return changes == null ? List.of() : changes;
   }

   public void save(NbtCompound tag) {
      NbtCompound mine = new NbtCompound();

      for(Meter meter : this.all.values()) {
         mine.putDouble(meter.name(), meter.value());
      }

      tag.put("Показатели", mine);
   }

   public void load(NbtCompound tag) {
      if (tag.contains("Показатели")) {
         NbtCompound mine = tag.getCompound("Показатели");

         for(Meter meter : this.all.values()) {
            if (mine.contains(meter.name())) {
               meter.set(mine.getDouble(meter.name()));
            }

            this.wasLevel.put(meter.name(), meter.level());
         }

      }
   }

   public static record Change(Meter meter, int from, int to) {
      public boolean down() {
         return this.to < this.from;
      }
   }
}
