package com.cobbleserverutils;

import com.cobblemon.mod.common.pokemon.Species;
import java.util.Comparator;
import kotlin.Metadata;
import kotlin.comparisons.ComparisonsKt;
import kotlin.jvm.internal.SourceDebugExtension;

public final class GachaPools$rebuild$merge$$inlined$sortedBy$1<T> implements Comparator<T> {
   @Override
   public final int compare(T a, T b) {
      Species it = (Species)a;
      int $i$a$_sortedBy_GachaPools$rebuild$merge$3 = 0;
      Comparable var10000 = it.getName();
      it = (Species)b;
      Comparable var5 = var10000;
      $i$a$_sortedBy_GachaPools$rebuild$merge$3 = 0;
      return ComparisonsKt.compareValues(var5, it.getName());
   }
}
