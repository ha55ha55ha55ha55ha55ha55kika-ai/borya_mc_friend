package net.donila.friend.nodes.built;

import net.donila.friend.nodes.Words;

final class DictionaryCheck {
   private DictionaryCheck() {
   }

   private static void everyWord() {
      Words.meterBelow("сытость", (double)1.0F);
      Words.meterAbove("сытость", (double)1.0F);
      Words.belt("сытость", new double[]{(double)3.0F, (double)5.0F, (double)7.0F}, "меньше 3", "от 3 до 5", "от 5 до 7", "7 и больше");
      Words.sumBelow("сытость", "сытость", (double)1.0F);
      Words.flagSet("проба");
      Words.markSet("проба");
      Words.counterReached("проба", (double)1.0F);
      Words.bagHas("лишнее");
      Words.costly(Words.playerNear((double)1.0F));
      Words.chestNear("игрока", (double)1.0F);
      Words.chance((double)0.5F);
      Words.switchOn("ходить за мной");
      Words.setFlag("проба");
      Words.clearFlag("проба");
      Words.setMark("проба", (double)1.0F);
      Words.countUp("проба");
      Words.resetCounters();
      Words.changeMeter("сытость", (double)1.0F);
      Words.goTo("сундук");
      Words.comeTo((double)1.0F);
      Words.putIntoChest("лишнее");
      Words.eat("скромное");
      Words.eatGift();
      Words.giveBack();
      Words.giveTo("лишнее", "число", 1, "скромное");
      Words.giftMatches("лишнее");
      Words.foodThatFits();
      Words.happened("игрок дал", "лишнее", (double)1.0F);
      Words.talk("проба", "проба", "да", (double)1.0F, "да", (double)1.0F, "проба");
      Words.waitFor((double)1.0F, (double)1.0F);
      Words.lookAt("игрока", (double)1.0F, (double)1.0F);
   }
}
