package com.cobbleserverutils.machine;
import com.cobbleserverutils.banner.Backgrounds39;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ScheduleBackgroundTest {
    @Test void encodedBannerKeepsItsAssetAndFraming(){var v=new Backgrounds39.View();v.asset="cobbleserverutils:textures/gui/banners/creation_reality.png";v.fit="COVER";v.focusX=72;v.focusY=31;v.zoom=145;var r=Backgrounds39.fromToken(ScheduleBackground.thumbnail(Backgrounds39.token(v)));assertEquals(v.asset,r.asset);assertEquals(72,r.focusX);assertEquals(31,r.focusY);assertEquals(145,r.zoom);assertFalse(r.effects);}
    @Test void plainResourcePathsRemainSupported(){var r=Backgrounds39.fromToken(ScheduleBackground.thumbnail("cobbleserverutils:textures/gui/banner_standard.png"));assertEquals("cobbleserverutils:textures/gui/banner_standard.png",r.asset);}
    @Test void uploadedBackgroundsUseTheExistingDownloadSystem(){String asset="upload:"+"a".repeat(64);assertEquals(asset,Backgrounds39.fromToken(ScheduleBackground.thumbnail(asset)).asset);}
    @Test void presetsRemainSupported(){assertEquals("preset:moonlight",Backgrounds39.fromToken(ScheduleBackground.thumbnail("preset:moonlight")).asset);}
    @Test void malformedTokensSafelyOmitArtwork(){for(String raw:new String[]{"cobblegacha39:!","cobblegacha39:","cobblegacha39:"+"x".repeat(3000),"BAD:InvalidPath.png","bad/../file.png"})assertEquals("",ScheduleBackground.thumbnail(raw));}
    @Test void missingBackgroundsAreSafe(){assertEquals("",ScheduleBackground.thumbnail(null));assertEquals("",ScheduleBackground.thumbnail(""));}
}
