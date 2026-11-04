package com.cobbleserverutils.banner;

import java.util.HashMap;
import java.util.Map;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;

public final class BannerPoolClientNet {
   private static final Object LOCK = new Object();
   private static final Map<Integer, BannerPoolClientNet.ChunkBatch> BATCHES = new HashMap<>();
   private static final Map<Integer, BannerPoolClientNet.ChunkBatch> EDITOR_BATCHES = new HashMap<>();

   private BannerPoolClientNet() {
   }

   public static void registerReceiver() {
      ClientPlayNetworking.registerGlobalReceiver(BannerPoolS2C.TYPE, (var0, var1) -> accept(var0.getData()));
   }

   private static void accept(String var0) {
      if (var0 != null) {
         if (var0.startsWith("@CBEDITORCHUNK|")) {
            acceptChunk(var0, "@CBEDITORCHUNK|", EDITOR_BATCHES, true);
         } else {
            if (!BannerEditorHooks.acceptControl(var0)) {
               if (!var0.startsWith("@CBCHUNK|")) {
                  BannerDirectHooks.acceptServerPoolData(var0);
               } else {
                  acceptChunk(var0, "@CBCHUNK|", BATCHES, false);
               }
            }
         }
      }
   }

   private static void acceptChunk(String var0, String var1, Map<Integer, BannerPoolClientNet.ChunkBatch> var2, boolean var3) {
      int var4 = var0.indexOf(10);
      if (var4 >= 0) {
         String[] var5 = var0.substring(0, var4).split("\\|", 4);
         if (var5.length >= 4) {
            try {
               int var6 = Integer.parseInt(var5[1]);
               int var7 = Integer.parseInt(var5[2]);
               int var8 = Integer.parseInt(var5[3]);
               if (var8 <= 0 || var8 > 512 || var7 < 0 || var7 >= var8) {
                  return;
               }

               String var9 = var0.substring(var4 + 1);
               String var10 = null;
               synchronized (LOCK) {
                  long var12 = System.currentTimeMillis();
                  var2.entrySet().removeIf(var2x -> var12 - ((BannerPoolClientNet.ChunkBatch)var2x.getValue()).createdAt > 30000L);
                  BannerPoolClientNet.ChunkBatch var14 = var2.computeIfAbsent(var6, var1x -> new BannerPoolClientNet.ChunkBatch(var8));
                  if (var14.parts.length != var8) {
                     var2.remove(var6);
                     return;
                  }

                  if (var14.parts[var7] == null) {
                     var14.parts[var7] = var9;
                     var14.received++;
                  }

                  if (var14.received == var8) {
                     StringBuilder var15 = new StringBuilder();

                     for (String var19 : var14.parts) {
                        var15.append(var19 == null ? "" : var19);
                     }

                     var10 = var15.toString();
                     var2.remove(var6);
                  }
               }

               if (var10 != null) {
                  System.out
                     .println(
                        "[CobbleGacha] Reassembled " + (var3 ? "editor" : "banner") + " sync chars=" + var10.length() + " chunks=" + var8 + " batch=" + var6
                     );
                  if (!BannerEditorHooks.acceptControl(var10)) {
                     BannerDirectHooks.acceptServerPoolData(var10);
                  }
               }
            } catch (Throwable var22) {
               System.err.println("[CobbleGacha] Failed to reassemble sync chunk: " + var22);
            }
         }
      }
   }

   private static final class ChunkBatch {
      final String[] parts;
      final long createdAt = System.currentTimeMillis();
      int received = 0;

      ChunkBatch(int var1) {
         this.parts = new String[var1];
      }
   }
}
