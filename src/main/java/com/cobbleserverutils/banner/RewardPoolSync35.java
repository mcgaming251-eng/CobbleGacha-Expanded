package com.cobbleserverutils.banner;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

/** Adds inherited item rewards to the viewer pool for banners using the default pool. */
public final class RewardPoolSync35 {
 private RewardPoolSync35() {}
 public static String append(String data) {
  if(data==null||data.isBlank())return data;
  try {
   Properties config=new Properties();Path path=ConfigPathHooks.relocate(Path.of("config","cobbleserverutils-banners.properties"));
   if(Files.exists(path))try(InputStream in=Files.newInputStream(path)){config.load(in);}
   Method spec=BannerEditorServerNet.class.getDeclaredMethod("legacyItemSpec");spec.setAccessible(true);
   @SuppressWarnings("unchecked") List<String> items=(List<String>)spec.invoke(null);
   return appendData(data,items,config);
  }catch(Exception e){System.err.println("[CobbleGacha] Could not sync inherited item reward previews: "+e);return data;}
 }
 static String appendData(String data,List<String> items,Properties config){
   if(items.isEmpty())return data;
   StringBuilder result=new StringBuilder(data);Set<String> seen=new HashSet<>();
   for(String line:data.split("\\n"))if(line.startsWith("I|")){String[] p=line.split("\\|",9);if(p.length>4)seen.add(p[1]+"|"+p[2]+"|"+p[4].toLowerCase(Locale.ROOT));}
   for(String line:data.split("\\n"))if(line.startsWith("B|")){
    String[] banner=line.split("\\|",12);if(banner.length<4||Boolean.parseBoolean(config.getProperty("banner."+banner[2]+".customPools","false")))continue;
    for(String item:items){String[] p=item.split("~",4);if(p.length<4||!Set.of("common","rare","epic").contains(p[1]))continue;
     String code=switch(p[1]){case "rare"->"R";case "epic"->"E";default->"C";};
     String key=banner[1]+"|"+code+"|"+p[0].toLowerCase(Locale.ROOT);if(!seen.add(key))continue;
     result.append("I|").append(banner[1]).append('|').append(code).append("|0|").append(p[0]).append('|').append(p[2]).append('|').append(p[3]).append("|0\n");
    }
   }
   return result.toString();
 }
}
