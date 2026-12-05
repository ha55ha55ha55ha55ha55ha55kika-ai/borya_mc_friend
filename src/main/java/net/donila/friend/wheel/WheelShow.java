package net.donila.friend.wheel;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;

public record WheelShow(String вопрос, List<Ответ> ответы, long кровать) implements CustomPayload {
   public static final String ПАПКА = "папка:";
   public static final CustomPayload.Id<WheelShow> TYPE = new CustomPayload.Id(McFriend.id("wheel_show"));
   public static final PacketCodec<PacketByteBuf, WheelShow> CODEC = CustomPayload.codecOf(WheelShow::write, WheelShow::read);

   public static List<Ответ> вПапке(List<Ответ> все, String папка) {
      List<Ответ> круг = new ArrayList();
      Set<String> уже = new HashSet();
      String начало = папка.isEmpty() ? "" : папка + "/";

      for(Ответ о : все) {
         if (о.папка().equals(папка)) {
            круг.add(о);
         } else if (о.папка().startsWith(начало) && о.папка().length() > начало.length()) {
            int конец = о.папка().indexOf(47, начало.length());
            String путь = конец < 0 ? о.папка() : о.папка().substring(0, конец);
            if (уже.add(путь)) {
               круг.add(new Ответ("папка:" + путь, путь.substring(начало.length()), true, "", папка));
            }
         }
      }

      return круг;
   }

   public static String имяПапки(String папка) {
      return папка.substring(папка.lastIndexOf(47) + 1);
   }

   public static String выше(String папка) {
      int i = папка.lastIndexOf(47);
      return i < 0 ? "" : папка.substring(0, i);
   }

   public CustomPayload.Id<? extends CustomPayload> getId() {
      return TYPE;
   }

   private void write(PacketByteBuf buf) {
      buf.writeString(this.вопрос);
      buf.writeVarInt(this.ответы.size());

      for(Ответ о : this.ответы) {
         buf.writeString(о.id());
         buf.writeString(о.текст());
         buf.method_52964(о.можно());
         buf.writeString(о.почему());
         buf.writeString(о.папка());
      }

      buf.method_52974(this.кровать);
   }

   private static WheelShow read(PacketByteBuf buf) {
      String вопрос = buf.readString();
      int n = buf.readVarInt();
      List<Ответ> ответы = new ArrayList(n);

      for(int i = 0; i < n; ++i) {
         ответы.add(new Ответ(buf.readString(), buf.readString(), buf.readBoolean(), buf.readString(), buf.readString()));
      }

      return new WheelShow(вопрос, ответы, buf.readLong());
   }

   public static record Ответ(String id, String текст, boolean можно, String почему, String папка) {
      public Ответ(String id, String текст, boolean можно, String почему) {
         this(id, текст, можно, почему, "");
      }

      public boolean папкаЛи() {
         return this.id.startsWith("папка:");
      }

      public String открывает() {
         return this.id.substring("папка:".length());
      }
   }
}
