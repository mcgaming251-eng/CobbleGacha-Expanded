"""Exercise the viewport classes extracted from both final JARs, with loader-shaped GUI fixtures."""
import argparse
from pathlib import Path
import subprocess
import zipfile

p=argparse.ArgumentParser()
p.add_argument('--java-home',type=Path,required=True)
p.add_argument('jars',type=Path,nargs='+')
args=p.parse_args()
root=Path(__file__).resolve().parents[1]
fixtures={
'com/cobbleserverutils/banner/BannerEditorHooks.java': '''package com.cobbleserverutils.banner;
public class BannerEditorHooks {
 public static int width,height;public static double x,y;public static boolean fail;
 public static void render(Object g,int w,int h){width=w;height=h;if(fail)throw new IllegalStateException("test");}
 public static boolean handleGlobalClick(double a,double b,int button,int w,int h){x=a;y=b;width=w;height=h;return true;}
}''',
'com/cobbleserverutils/banner/PokemonSettingsUi375.java': '''package com.cobbleserverutils.banner;
public class PokemonSettingsUi375 {public static boolean open;public static boolean isOpen(){return open;}}''',
'com/cobbleserverutils/quest/QuestClient67.java': '''package com.cobbleserverutils.quest;
public class QuestClient67 {
 public static boolean editorModalOpen(){return false;}
 public static boolean renderExclusiveEditor(Object g,int w,int h){return false;}
 public static void editorButton(Object g,int w,int h){}
 public static boolean editorClick(double x,double y,int b,int w,int h){return false;}
}''',
'com/cobbleserverutils/economy/ShopClient67.java': '''package com.cobbleserverutils.economy;
public class ShopClient67 {
 public static void editorButton(Object g,int w){}
 public static boolean editorClick(double x,double y,int b,int w){return false;}
}''',
'EditorScalingCheck.java': '''import com.cobbleserverutils.client.ResponsiveUi66;
import com.cobbleserverutils.banner.*;
public class EditorScalingCheck {
 static int checks;static void check(boolean v){checks++;if(!v)throw new AssertionError("Check "+checks);}
 public static class Pose {int depth;public void method_22903(){depth++;}public void method_22909(){depth--;}public void method_22905(float x,float y,float z){check(x>0&&x==y&&z==1);}}
 public static class Gui {public final Pose pose=new Pose();public Pose method_51448(){return pose;}public void method_51452(){}public void method_25296(int a,int b,int c,int d,int e,int f){check(a<c&&b<d);}}
 public static void main(String[] args){
  for(int[] resolution:new int[][]{{1920,1080},{2560,1440},{3840,2160},{1366,768},{1280,720},{1024,768},{2560,1080}})
  for(int scale=1;scale<=6;scale++){
   int w=(int)Math.ceil(resolution[0]/(double)scale),h=(int)Math.ceil(resolution[1]/(double)scale);
   Gui gui=new Gui();ResponsiveUi66.background(gui,0,0,w,h,0,0);
   for(boolean pokemon:new boolean[]{false,true}){
    PokemonSettingsUi375.open=pokemon;var v=ResponsiveUi66.editor(w,h);
    check(v.width()>=(pokemon?1280:960)&&v.height()>=(pokemon?720:576));
    check(v.width()*v.scale()<=w+1e-5&&v.height()*v.scale()<=h+1e-5);
    ResponsiveUi66.renderEditor(gui,w,h);check(gui.pose.depth==0&&BannerEditorHooks.width==v.width()&&BannerEditorHooks.height==v.height());
    int panelWidth=Math.min(920,v.width()-36),panelHeight=Math.min(540,v.height()-36);
    check(142+80<panelWidth-480-210);check(panelHeight-386>=70);
    for(double x:new double[]{(v.width()-panelWidth)/2.0+455+182,(v.width()-panelWidth)/2.0+455+panelWidth-480-160,v.width()-52}){
     double y=123.5;check(ResponsiveUi66.clickEditor(x*v.scale(),y*v.scale(),0,w,h));check(Math.abs(BannerEditorHooks.x-x)<1e-5&&Math.abs(BannerEditorHooks.y-y)<1e-5);
    }
   }
  }
  BannerEditorHooks.fail=true;Gui gui=new Gui();try{ResponsiveUi66.renderEditor(gui,480,270);throw new AssertionError();}catch(IllegalStateException expected){check(gui.pose.depth==0);}
  System.out.println("PASS "+checks+" checks: 7 resolutions, 6 GUI scales, default/Pokemon overlays, input coordinates and matrix restoration; intermediary GUI reflection.");
 }
}'''
}
for jar in args.jars:
 work=root/'build/editor-scaling-check'/jar.stem
 work.mkdir(parents=True,exist_ok=True)
 with zipfile.ZipFile(jar) as z:
  for name in z.namelist():
   if name.startswith('com/cobbleserverutils/client/ResponsiveUi66') and name.endswith('.class'):
    target=work/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(z.read(name))
 for name,source in fixtures.items():
  target=work/name;target.parent.mkdir(parents=True,exist_ok=True);target.write_text(source,encoding='utf-8')
 command=['--release','21','-cp',str(work),'-d',str(work),*[str(work/name) for name in fixtures]]
 argfile=work/'compile.args';argfile.write_text('\n'.join('"'+s.replace('\\','/')+'"' for s in command),encoding='utf-8')
 subprocess.run([str(args.java_home/'bin/javac.exe'),'@'+str(argfile)],check=True)
 result=subprocess.run([str(args.java_home/'bin/java.exe'),'-cp',str(work),'EditorScalingCheck'],text=True,capture_output=True,check=True)
 (work/'result.txt').write_text(result.stdout,encoding='utf-8');print(jar.name+': '+result.stdout.strip())
