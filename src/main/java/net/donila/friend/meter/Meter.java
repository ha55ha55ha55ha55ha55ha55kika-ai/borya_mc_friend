package net.donila.friend.meter;

public final class Meter {
   public static final int TICKS_PER_MINUTE = 1200;
   private final String name;
   private final double min;
   private final double max;
   private final double[] edges;
   private double value;
   private double perMinute;
   private double speed = (double)1.0F;

   public Meter(String name, double min, double max, double start, double perMinute, double... edges) {
      this.name = name;
      this.min = min;
      this.max = max;
      this.perMinute = perMinute;
      this.edges = edges == null ? new double[0] : (double[])(([D)edges).clone();
      this.value = this.clamp(start);
   }

   public String name() {
      return this.name;
   }

   public double value() {
      return this.value;
   }

   public double min() {
      return this.min;
   }

   public double max() {
      return this.max;
   }

   public double[] edges() {
      return (double[])this.edges.clone();
   }

   public int level() {
      int level = 0;

      for(double edge : this.edges) {
         if (this.value >= edge) {
            ++level;
         }
      }

      return level;
   }

   public int levels() {
      return this.edges.length + 1;
   }

   public void set(double to) {
      this.value = this.clamp(to);
   }

   public void add(double howMuch) {
      this.value = this.clamp(this.value + howMuch);
   }

   void drain() {
      if (this.perMinute != (double)0.0F && this.speed != (double)0.0F) {
         this.value = this.clamp(this.value - this.perMinute * this.speed / (double)1200.0F);
      }
   }

   public double perMinute() {
      return this.perMinute;
   }

   public void perMinute(double howMuch) {
      this.perMinute = howMuch;
   }

   public double speed() {
      return this.speed;
   }

   public void speed(double multiplier) {
      this.speed = Math.max((double)0.0F, multiplier);
   }

   private double clamp(double raw) {
      return Math.max(this.min, Math.min(this.max, raw));
   }

   public String toString() {
      return String.format("%s %.2f (пояс %d из %d)", this.name, this.value, this.level(), this.levels() - 1);
   }
}
