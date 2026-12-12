package com.cobbleserverutils.machine;

import com.cobbleserverutils.machine.client.MachineModel;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MachineRenderPlanTest {
    private Matrix4f[] reference(MachineModel model,int clip,float seconds){
        Matrix4f[] matrices=new Matrix4f[model.groups.length];float[] position=new float[3],rotation=new float[3],scale=new float[3];
        for(int i=0;i<matrices.length;i++){
            var g=model.groups[i];Arrays.fill(position,0);Arrays.fill(rotation,0);Arrays.fill(scale,1);
            if(g.clips()[clip][0]!=null)g.clips()[clip][0].sample(seconds,position);
            if(g.clips()[clip][1]!=null)g.clips()[clip][1].sample(seconds,rotation);
            if(g.clips()[clip][2]!=null)g.clips()[clip][2].sample(seconds,scale);
            var m=matrices[i]=g.parent()<0?new Matrix4f():new Matrix4f(matrices[g.parent()]);float[] p=g.pivot();float radians=(float)Math.PI/180;
            m.translate(p[0]+position[0]/16,p[1]+position[1]/16,p[2]+position[2]/16).rotateZ(rotation[2]*radians).rotateY(rotation[1]*radians).rotateX(rotation[0]*radians).scale(scale[0],scale[1],scale[2]).translate(-p[0],-p[1],-p[2]);
        }return matrices;
    }
    @Test void cachedAnimationsMatchOriginalAtEveryClipAndVariant(){
        for(var variant:MachineVariants.ALL){var model=new MachineModel(variant.model());
            for(float time:new float[]{0,.013f,.15f,.7f,1.25f,2.7f,3.8f,4.73f,5.97f,11.9f,0})for(int clip=0;clip<8;clip++){
                var expected=reference(model,clip,time);var actual=model.animate(clip>0,time,clip-1);
                for(int i=0;i<actual.length;i++)assertArrayEquals(expected[i].get(new float[16]),actual[i].get(new float[16]),.000001f,variant.id()+" clip "+clip+" group "+i);
            }
        }
    }
    @Test void sharedFrameCacheDoesNotMixIdleAndDispenseClips(){var model=new MachineModel("claw_neon");var idle=model.animate(false,2,0);float[] saved=idle[1].get(new float[16]);model.animate(true,2,6);assertArrayEquals(saved,idle[1].get(new float[16]));assertSame(idle,model.animate(false,2,0));}
    @Test void preparedPassesKeepEveryFaceAndItsOriginalDrawOrder(){
        for(var variant:MachineVariants.ALL){var model=new MachineModel(variant.model());
            for(int pass=0;pass<model.passes.length;pass++){
                int at=0;
                for(int phase=0;phase<model.cubes.length;phase++){
                    var cube=model.cubes[phase];if(pass!=3&&(cube.glass()?1:cube.emissive()?2:0)!=pass)continue;if(pass==3&&!cube.emissive())continue;
                    List<MachineModel.Face> faces=new ArrayList<>();for(var f:cube.faces())if(f.lcd()==(pass==3))faces.add(f);if(faces.isEmpty())continue;
                    var prepared=model.passes[pass][at++];assertSame(cube,prepared.source());assertEquals(phase,prepared.phase());assertEquals(faces.size(),prepared.faces().length);
                    for(int i=0;i<faces.size();i++)assertSame(faces.get(i),prepared.faces()[i].source());
                }assertEquals(at,model.passes[pass].length);
            }
        }
    }
    @Test void lcdSamplingMatchesOriginalAcrossTheEntireScroll(){
        for(var variant:MachineVariants.ALL){var model=new MachineModel(variant.model());
            if(!model.hasLcd)continue;for(var cube:model.passes[3])for(var draw:cube.faces())for(int frame:new int[]{0,1,57,119,239}){
                float[] uv=draw.source().uv();float left=Math.min(uv[0],uv[2]),right=Math.max(uv[0],uv[2]),top=Math.min(uv[1],uv[5]),bottom=Math.max(uv[1],uv[5]);float scroll=frame/240f;
                for(int i=0;i<4;i++){assertEquals(((uv[i*2]-left)/(right-left)+1-scroll)*.5f,draw.uv()[i*2]+(1-scroll)*.5f,.0000001f);assertEquals((uv[i*2+1]-top)/(bottom-top),draw.uv()[i*2+1],.0000001f);}
            }
        }
    }
}
