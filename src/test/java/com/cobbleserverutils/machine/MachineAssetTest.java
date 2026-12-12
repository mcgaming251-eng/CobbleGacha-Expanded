package com.cobbleserverutils.machine;

import com.cobbleserverutils.machine.client.MachineModel;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MachineAssetTest {
    @Test void collectionHasTenOfEachKindAndAllAssets() throws Exception {
        assertEquals(20,MachineVariants.ALL.length);
        assertEquals(10,Arrays.stream(MachineVariants.ALL).filter(MachineVariants.Variant::claw).count());
        assertEquals(20,Arrays.stream(MachineVariants.ALL).map(MachineVariants.Variant::id).distinct().count());
        for (var variant : MachineVariants.ALL) {
            for (String resource : List.of("textures/block/"+variant.id()+".png", "models/item/"+variant.id()+".json", "blockstates/"+variant.id()+".json")) {
                try (var stream=getClass().getResourceAsStream("/assets/cobbleserverutils/"+resource)) { assertNotNull(stream,resource); }
            }
        }
    }
    @Test void everyPickHasFiniteAnimationsAndValidColourCoordinates() {
        for (String name : Arrays.stream(MachineVariants.ALL).map(MachineVariants.Variant::model).toList()) {
            MachineModel model=new MachineModel(name);
            for (int pick=0;pick<7;pick++) {
                for (int frame=0;frame<=360;frame++)
                    for (var matrix:model.animate(true,frame/60f,pick)) assertTrue(matrix.isFinite(),name+" pick "+pick);
            }
            for (var cube:model.cubes) for (var face:cube.faces()) if(face.uvChoices()!=null) {
                assertEquals(7,face.uvChoices().length);
                for(float[] uv:face.uvChoices()) { assertEquals(8,uv.length); for(float v:uv) assertTrue(v>=0 && v<=1); }
            }
        }
    }
    @Test void exportedOpaqueSurfacesDoNotFightForTheSameDepth() {
        for (String name : Arrays.stream(MachineVariants.ALL).map(MachineVariants.Variant::model).toList()) {
            MachineModel model = new MachineModel(name);
            Map<String,List<float[]>> planes = new HashMap<>();
            for (var cube : model.cubes) {
                if (cube.glass()) continue;
                for (var face : cube.faces()) {
                    float[] n = face.normal(), v = face.vertices();
                    int axis = n[0] != 0 ? 0 : n[1] != 0 ? 1 : 2;
                    int a = (axis + 1) % 3, b = (axis + 2) % 3;
                    float[] rect = {Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY};
                    for (int i=0;i<4;i++) {
                        rect[0]=Math.min(rect[0],v[i*3+a]);rect[1]=Math.min(rect[1],v[i*3+b]);
                        rect[2]=Math.max(rect[2],v[i*3+a]);rect[3]=Math.max(rect[3],v[i*3+b]);
                    }
                    String key = cube.group()+":"+Arrays.toString(n)+":"+Math.round(v[axis]*1_000_000);
                    var previous = planes.computeIfAbsent(key,k -> new ArrayList<>());
                    for (float[] r : previous) assertTrue(
                        Math.min(rect[2],r[2])-Math.max(rect[0],r[0]) < 0.000001f ||
                        Math.min(rect[3],r[3])-Math.max(rect[1],r[1]) < 0.000001f,
                        name+" has coplanar overlapping faces in "+key);
                    previous.add(rect);
                }
            }
        }
    }
    @Test void letteringReadsLeftToRightFromOutsideEveryVerticalFace() {
        for (var variant : MachineVariants.ALL) {
            var model = new MachineModel(variant.model());
            assertTrue(Arrays.stream(model.cubes).anyMatch(MachineModel.Cube::emissive), variant.model());
            for (var cube : model.cubes) for (var face : cube.faces()) {
                float[] n=face.normal(), v=face.vertices(), uv=face.uv();
                if (n[1] != 0) continue;
                float rightward=(v[3]-v[0])*n[2]-(v[5]-v[2])*n[0];
                assertTrue(rightward*(uv[2]-uv[0]) > 0, variant.model()+" mirrored vertical face");
            }
        }
    }

    @Test void footprintHasExactlyTwelveUniqueCellsAndOneAnchor() {
        Set<String> positions = new HashSet<>();
        for (int i = 0; i < MachineFootprint.PARTS; i++) {
            assertTrue(MachineFootprint.x(i) >= 0 && MachineFootprint.x(i) < 2);
            assertTrue(MachineFootprint.z(i) >= 0 && MachineFootprint.z(i) < 2);
            assertTrue(MachineFootprint.y(i) >= 0 && MachineFootprint.y(i) < 3);
            positions.add(MachineFootprint.x(i) + ":" + MachineFootprint.y(i) + ":" + MachineFootprint.z(i));
        }
        assertEquals(12, positions.size());
        assertEquals("0:0:0", MachineFootprint.x(0) + ":" + MachineFootprint.y(0) + ":" + MachineFootprint.z(0));
    }
    @Test void allRigsHaveValidGeometryAndFiniteAnimationThroughoutClips() {
        for (String name : Arrays.stream(MachineVariants.ALL).map(MachineVariants.Variant::model).toList()) {
            MachineModel model = new MachineModel(name);
            if (List.of("classic", "neon", "claw").contains(name))
                assertEquals(name.equals("classic") ? 309 : name.equals("neon") ? 380 : 206, model.cubes.length);
            else assertTrue(model.cubes.length > 184 && model.cubes.length < 400, name);
            assertTrue(Arrays.stream(model.cubes).anyMatch(MachineModel.Cube::glass));
            if (name.equals("neon")) assertTrue(Arrays.stream(model.cubes).anyMatch(MachineModel.Cube::emissive));
            for (var cube : model.cubes) {
                assertTrue(cube.group() >= 0 && cube.group() < model.groups.length);
                for (var face : cube.faces()) {
                    assertEquals(12, face.vertices().length); assertEquals(8, face.uv().length);
                    for (float uv : face.uv()) assertTrue(uv >= 0 && uv <= 1);
                }
            }
            for (boolean opening : List.of(false, true)) {
                for (int frame = 0; frame <= (opening ? 360 : 720); frame++) {
                    for (var matrix : model.animate(opening, frame / 60f)) assertTrue(matrix.isFinite(), name + " frame " + frame);
                }
            }
        }
    }
}
