package net.donila.friend.perception;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;

import java.util.HashMap;
import java.util.Map;

public final class Descriptions {
   private static final Map<Block, String> BY_BLOCK = new HashMap();
   private static final String UNKNOWN = "какой-то незнакомый камень, внутри что-то есть";

   private Descriptions() {
   }

   private static void describe(String text, Block... blocks) {
      for(Block block : blocks) {
         BY_BLOCK.put(block, text);
      }

   }

   public static String of(Block block) {
      return (String)BY_BLOCK.getOrDefault(block, "какой-то незнакомый камень, внутри что-то есть");
   }

   static {
      describe("чёрные матовые пятна в сером камне", Blocks.field_10418);
      describe("угольно-чёрные пятна в почти чёрном камне", Blocks.field_29219);
      describe("бледно-рыжие продолговатые потёки в сером камне", Blocks.field_10212);
      describe("бледно-рыжие потёки в тёмно-сером камне", Blocks.field_29027);
      describe("оранжевые и зеленоватые пятна вперемешку в сером камне", Blocks.field_27120);
      describe("оранжевые и зеленоватые пятна в тёмно-сером камне", Blocks.field_29221);
      describe("крупные жёлтые блестящие капли в сером камне", Blocks.field_10571);
      describe("жёлтые блестящие капли в тёмно-сером камне", Blocks.field_29026);
      describe("ярко-красные округлые пятна в сером камне", Blocks.field_10080);
      describe("ярко-красные пятна в тёмно-сером камне", Blocks.field_29030);
      describe("ярко-синие угловатые крапины в сером камне", Blocks.field_10090);
      describe("ярко-синие крапины в тёмно-сером камне", Blocks.field_29028);
      describe("ярко-зелёные кристаллики в сером камне", Blocks.field_10013);
      describe("ярко-зелёные кристаллики в тёмно-сером камне", Blocks.field_29220);
      describe("бирюзовые угловатые кристаллы, светлые на изломе, в сером камне", Blocks.field_10442);
      describe("бирюзовые кристаллы в тёмно-сером камне", Blocks.field_29029);
      describe("мелкие жёлтые крапинки в тёмно-красной ноздреватой породе", Blocks.field_23077);
      describe("белые изогнутые полосы в тёмно-красной ноздреватой породе", Blocks.field_10213);
      describe("бурый металлический блок с тёмными разводами, без блеска", Blocks.field_22109);
   }
}
