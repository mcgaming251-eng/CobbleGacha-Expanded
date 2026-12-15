package com.cobbleserverutils.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;

public final class PokemonPreviewCompat {
   private static volatile boolean resolved;
   private static volatile Method direct17;
   private static volatile Method direct18;
   private static volatile Method fromEulerDegrees;
   private static volatile Class<?> floatingStateClass;
   private static volatile Object poseProfile;
   private static volatile Object transformProfile;
   private static final Map<Object, PokemonPreviewCompat.Preview> REGISTERED = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<String, Object> STATES = new LinkedHashMap<String, Object>(32, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, Object> var1) {
         return this.size() > 256;
      }
   };
   private static volatile boolean loggedSuccess;
   private static volatile boolean loggedFailure;

   private PokemonPreviewCompat() {
   }

   public static void register(Object var0, Object var1) {
      if (var0 != null && var1 != null) {
         REGISTERED.put(var0, new PokemonPreviewCompat.Preview(componentSnapshot(var0), var1));
      }
   }

   public static boolean draw(Object var0, Object var1, int var2, int var3) {
      if (var0 != null && var1 != null) {
         String var4 = "start";
         Object var5 = null;
         boolean var6 = false;

         boolean var13;
         try {
            var4 = "renderable";
            PokemonPreviewCompat.Preview var7 = REGISTERED.get(var1);
            Object var28 = componentSnapshot(var1);
            Object var9;
            if (var7 != null && var28 != null && var28.equals(var7.components())) {
               var9 = var7.renderable();
            } else {
               var9 = renderableFromStack(var1);
               if (var9 != null) {
                  REGISTERED.put(var1, new PokemonPreviewCompat.Preview(var28, var9));
               } else if (var7 != null && var28 == null) {
                  var9 = var7.renderable();
               }
            }

            if (var9 == null) {
               return false;
            }

            var4 = "resolve";
            resolve();
            var4 = "pose";
            var5 = invokePublicNoArg(var0, "pose", "getMatrices", "method_51448");
            if (var5 == null) {
               throw new NoSuchMethodException("GUI pose/getMatrices/pose");
            }

            var4 = "state";
            Object var10 = stateFor(var9);
            var4 = "flush-background";
            invokePublicNoArgRequired(var0, "flush", "draw", "method_51452");
            var4 = "push";
            invokePublicNoArgRequired(var5, "pushPose", "push", "method_22903");
            var6 = true;
            var4 = "transform";
            FittedPokemonPreview.subject(var9);
            FittedPokemonPreview.before(var10, var5);
            invokeNumeric3(var5, new String[]{"translate", "method_22904"}, var2 + 8.0, var3 + 1.0, 0.0);
            invokeNumeric3(var5, new String[]{"scale", "method_22905"}, 1.6, 1.6, FittedPokemonPreview.depth());
            var4 = "rotation";
            Object var11 = nativeRotation();
            var4 = "native-draw";
            float var12 = PreviewAnimationClock.step(var10);
            if (direct18 != null) {
               direct18.invoke(null, var9, var5, var11, poseProfile, var10, var12, 4.5F, transformProfile, false, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 13);
            } else {
               if (direct17 == null) {
                  return false;
               }

               direct17.invoke(null, var9, var5, var11, poseProfile, var10, var12, 4.5F, true, false, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F);
            }

            FittedPokemonPreview.after(var10, var5);
            var4 = "pop";
            invokePublicNoArgRequired(var5, "popPose", "pop", "method_22909");
            var6 = false;
            var4 = "flush";
            invokePublicNoArgRequired(var0, "flush", "draw", "method_51452");
            if (!loggedSuccess) {
               loggedSuccess = true;
               System.out
                  .println(
                     "[CobbleGacha] Fitted animated Pokemon preview bridge 3.7.59 active: Cobblemon "
                        + (direct18 != null ? "1.8" : "1.7")
                        + ", GUI="
                        + var0.getClass().getName()
                  );
            }

            var13 = true;
         } catch (Throwable var25) {
            if (!loggedFailure) {
               loggedFailure = true;
               Throwable var8 = root(var25);
               System.err.println("[CobbleGacha] Pokemon preview bridge failed at " + var4 + ": " + var8.getClass().getName() + ": " + var8.getMessage());
               var8.printStackTrace();
            }

            return false;
         } finally {
            if (var6 && var5 != null) {
               try {
                  invokePublicNoArgRequired(var5, "popPose", "pop", "method_22909");
               } catch (Throwable var24) {
               }
            }
         }

         return var13;
      } else {
         return false;
      }
   }

   private static void resolve() throws Exception {
      if (!resolved) {
         synchronized (PokemonPreviewCompat.class) {
            if (!resolved) {
               floatingStateClass = Class.forName("com.cobblemon.mod.common.client.render.models.blockbench.FloatingState");
               Class var1 = Class.forName("com.cobblemon.mod.common.entity.PoseType");
               poseProfile = publicStaticField(var1, "PROFILE");

               try {
                  Class var2 = Class.forName("com.cobblemon.mod.common.client.gui.ProfileTransformType");
                  transformProfile = publicStaticField(var2, "PROFILE");
               } catch (Throwable var9) {
                  transformProfile = null;
               }

               try {
                  Class var12 = Class.forName("com.cobblemon.mod.common.util.math.QuaternionUtilsKt");

                  for (Method var6 : var12.getMethods()) {
                     if (Modifier.isStatic(var6.getModifiers()) && var6.getName().equals("fromEulerXYZDegrees") && var6.getParameterCount() == 2) {
                        fromEulerDegrees = var6;
                        break;
                     }
                  }
               } catch (Throwable var10) {
               }

               Class var13 = Class.forName("com.cobblemon.mod.common.client.gui.PokemonGuiUtilsKt");

               for (Method var17 : var13.getMethods()) {
                  if (Modifier.isStatic(var17.getModifiers()) && var17.getName().equals("drawProfilePokemon")) {
                     Class[] var7 = var17.getParameterTypes();
                     if (var7.length != 0 && var7[0].getName().equals("com.cobblemon.mod.common.pokemon.RenderablePokemon")) {
                        if (var7.length == 16
                           && var7[7].getName().equals("com.cobblemon.mod.common.client.gui.ProfileTransformType")
                           && var7[8] == boolean.class
                           && var7[15] == int.class) {
                           direct18 = var17;
                        } else if (var7.length == 15 && var7[7] == boolean.class && var7[8] == boolean.class) {
                           direct17 = var17;
                        }
                     }
                  }
               }

               if (direct18 == null && direct17 == null) {
                  throw new NoSuchMethodException("Cobblemon drawProfilePokemon(RenderablePokemon, ...) not found");
               } else if (poseProfile == null) {
                  throw new NoSuchFieldException("PoseType.PROFILE");
               } else if (direct18 != null && transformProfile == null) {
                  throw new NoSuchFieldException("ProfileTransformType.PROFILE");
               } else {
                  resolved = true;
               }
            }
         }
      }
   }

   private static Object renderableFromStack(Object var0) throws Exception {
      Object var1 = invokePublicNoArg(var0, "getItem", "method_7909");
      if (var1 == null) {
         return null;
      } else {
         Method var2 = findPublicCompatible(var1.getClass(), "getSpeciesAndAspects", var0);
         if (var2 != null) {
            Object var3 = var2.invoke(var1, var0);
            if (var3 == null) {
               return null;
            }

            Object var4 = invokePublicNoArg(var3, "getFirst");
            if (var4 != null && invokePublicNoArg(var3, "getSecond") instanceof Set var6) {
               return createRenderable(var4, var6);
            }
         }

         return null;
      }
   }

   public static Object createRenderable(Object var0, Set<?> var1) throws Exception {
      Class var2 = Class.forName("com.cobblemon.mod.common.pokemon.RenderablePokemon");

      for (Constructor var6 : var2.getConstructors()) {
         Class[] var7 = var6.getParameterTypes();
         if (var7.length == 3 && var7[0].isInstance(var0) && var7[1].isInstance(var1)) {
            Object var8 = null;

            for (String var12 : new String[]{"EMPTY", "field_8037"}) {
               try {
                  var8 = var7[2].getField(var12).get(null);
                  break;
               } catch (NoSuchFieldException var14) {
               }
            }

            if (var8 == null) {
               throw new NoSuchFieldException("ItemStack.EMPTY");
            }

            return var6.newInstance(var0, Set.copyOf(var1), var8);
         }
      }

      throw new NoSuchMethodException("RenderablePokemon(Species, Set, ItemStack)");
   }

   private static Object componentSnapshot(Object var0) {
      try {
         return invokePublicNoArg(var0, "getComponentsPatch", "getComponentChanges", "method_57380");
      } catch (Exception var2) {
         return null;
      }
   }

   private static Object stateFor(Object var0) throws Exception {
      String var1 = renderableKey(var0);
      synchronized (STATES) {
         Object var3 = STATES.get(var1);
         if (var3 != null) {
            return var3;
         } else {
            Object var4 = floatingStateClass.getConstructor().newInstance();
            STATES.put(var1, var4);
            return var4;
         }
      }
   }

   private static String renderableKey(Object var0) {
      try {
         Object var1 = invokePublicNoArg(var0, "getSpecies");
         Object var2 = var1 == null ? null : invokePublicNoArg(var1, "getResourceIdentifier", "getIdentifier");
         Object var3 = invokePublicNoArg(var0, "getAspects");
         String var4 = "";
         if (var3 instanceof Iterable var5) {
            ArrayList var6 = new ArrayList();

            for (Object var8 : var5) {
               if (var8 != null) {
                  var6.add(String.valueOf(var8));
               }
            }

            Collections.sort(var6);
            var4 = var6.toString();
         }

         return var2 + "|" + var4;
      } catch (Throwable var9) {
         return var0.getClass().getName() + "@" + System.identityHashCode(var0);
      }
   }

   private static Object nativeRotation() throws Exception {
      Class var0 = Class.forName("org.joml.Quaternionf");
      Object var1 = var0.getConstructor().newInstance();
      float yaw = 35.0F + FittedPokemonPreview.yaw();
      if (fromEulerDegrees != null) {
         try {
            Class var2 = Class.forName("org.joml.Vector3f");
            Object var3 = var2.getConstructor(float.class, float.class, float.class).newInstance(FittedPokemonPreview.pitch(), yaw, 0.0F);
            Object var4 = fromEulerDegrees.invoke(null, var1, var3);
            if (var4 != null) {
               return var4;
            }
         } catch (Throwable var5) {
         }
      }

      Method var6 = var0.getMethod("rotationXYZ", float.class, float.class, float.class);
      var6.invoke(var1, (float)Math.toRadians(FittedPokemonPreview.pitch()), (float)Math.toRadians(yaw), 0.0F);
      return var1;
   }

   private static Object publicStaticField(Class<?> var0, String var1) throws Exception {
      Field var2 = var0.getField(var1);
      return var2.get(null);
   }

   private static Method findPublicCompatible(Class<?> var0, String var1, Object var2) {
      for (Method var6 : var0.getMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == 1) {
            Class var7 = var6.getParameterTypes()[0];
            if (var2 == null || var7.isInstance(var2) || var7.isAssignableFrom(var2.getClass())) {
               return var6;
            }
         }
      }

      return null;
   }

   private static Object invokePublicNoArg(Object var0, String... var1) throws Exception {
      if (var0 == null) {
         return null;
      } else {
         for (String var5 : var1) {
            try {
               Method var6 = var0.getClass().getMethod(var5);
               return var6.invoke(var0);
            } catch (NoSuchMethodException var7) {
            }
         }

         return null;
      }
   }

   private static void invokePublicNoArgRequired(Object var0, String... var1) throws Exception {
      for (String var5 : var1) {
         try {
            Method var6 = var0.getClass().getMethod(var5);
            var6.invoke(var0);
            return;
         } catch (NoSuchMethodException var7) {
         }
      }

      throw new NoSuchMethodException(String.join("/", var1));
   }

   private static void invokeNumeric3(Object var0, String[] var1, double var2, double var4, double var6) throws Exception {
      for (String var11 : var1) {
         for (Method var15 : var0.getClass().getMethods()) {
            if (var15.getName().equals(var11) && var15.getParameterCount() == 3) {
               Class[] var16 = var15.getParameterTypes();

               try {
                  var15.invoke(var0, number(var2, var16[0]), number(var4, var16[1]), number(var6, var16[2]));
                  return;
               } catch (IllegalArgumentException var18) {
               }
            }
         }
      }

      throw new NoSuchMethodException(String.join("/", var1));
   }

   private static Object number(double var0, Class<?> var2) {
      if (var2 == float.class || var2 == Float.class) {
         return (float)var0;
      } else if (var2 == int.class || var2 == Integer.class) {
         return (int)var0;
      } else {
         return var2 != long.class && var2 != Long.class ? var0 : (long)var0;
      }
   }

   private static Throwable root(Throwable var0) {
      Throwable var1 = var0;

      while (var1.getCause() != null && var1.getCause() != var1) {
         var1 = var1.getCause();
      }

      return var1;
   }

   private record Preview(Object components, Object renderable) {
   }
}
