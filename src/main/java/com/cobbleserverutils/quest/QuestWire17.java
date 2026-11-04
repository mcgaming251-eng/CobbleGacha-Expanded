package com.cobbleserverutils.quest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class QuestWire17 {
   public static final int MAX_TEXT = 1048576;

   public static String pack(String var0) {
      byte[] var1 = var0.getBytes(StandardCharsets.UTF_8);
      if (var1.length > 1048576) {
         throw new IllegalArgumentException("Quest library is too large");
      } else {
         try {
            ByteArrayOutputStream var2 = new ByteArrayOutputStream();
            GZIPOutputStream var3 = new GZIPOutputStream(var2);

            try {
               var3.write(var1);
            } catch (Throwable var7) {
               try {
                  var3.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }

               throw var7;
            }

            var3.close();
            String var9 = "GZ:" + Base64.getEncoder().encodeToString(var2.toByteArray());
            if (var9.length() > 32700) {
               throw new IllegalArgumentException("Quest library exceeds the network limit");
            } else {
               return var9;
            }
         } catch (IOException var8) {
            throw new IllegalStateException(var8);
         }
      }
   }

   public static String unpack(String var0) {
      if (!var0.startsWith("GZ:")) {
         return var0;
      } else if (var0.length() > 32700) {
         throw new IllegalArgumentException("Quest packet is too large");
      } else {
         try {
            String var3;
            try (GZIPInputStream var1 = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(var0.substring(3))))) {
               byte[] var2 = var1.readNBytes(1048577);
               if (var2.length > 1048576) {
                  throw new IllegalArgumentException("Expanded quest packet is too large");
               }

               var3 = new String(var2, StandardCharsets.UTF_8);
            }

            return var3;
         } catch (IOException var6) {
            throw new IllegalArgumentException("Invalid quest packet", var6);
         }
      }
   }
}
