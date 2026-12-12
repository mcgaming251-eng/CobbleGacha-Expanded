package com.cobbleserverutils.machine;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class ScheduleSnapTest {
    private static final long MIN=60_000;
    private SchedulePlan.Entry neighbour(){var e=new SchedulePlan.Entry();e.banner="other";e.start=123*MIN;e.duration=47*MIN;return e;}
    private ScheduleSnap.Result snap(long raw,long duration,boolean fine){return ScheduleSnap.resolve(raw,duration,0,fine?MIN:15*MIN,6*MIN,MIN,"moving",List.of(neighbour()),fine);}
    @Test void adjoiningCardsMeetExactlyEvenOffTheGrid(){var r=snap(173*MIN,60*MIN,false);assertEquals(170*MIN,r.start());assertEquals(170*MIN,r.guide());assertTrue(r.aligned());}
    @Test void startsAlignAcrossTracks(){assertEquals(123*MIN,snap(125*MIN,60*MIN,false).start());}
    @Test void rightEdgesCanAlignWithOtherRightEdges(){var r=snap(112*MIN,60*MIN,false);assertEquals(110*MIN,r.start());assertEquals(170*MIN,r.guide());}
    @Test void finePlacementDoesNotStickToNeighbouringEdges(){var r=snap(173*MIN,60*MIN,true);assertEquals(173*MIN,r.start());assertFalse(r.aligned());}
    @Test void farAwayCardsUseNearestGridPoint(){var r=snap(212*MIN,20*MIN,false);assertEquals(210*MIN,r.start());assertFalse(r.aligned());}
    @Test void aCardCannotMagnetizeToItsOldPosition(){var e=neighbour();e.banner="moving";var r=ScheduleSnap.resolve(125*MIN,60*MIN,0,15*MIN,6*MIN,MIN,"moving",List.of(e),false);assertEquals(120*MIN,r.start());assertFalse(r.aligned());}
    @Test void pastBoundariesCannotPullACardIntoThePast(){var r=ScheduleSnap.resolve(168*MIN,60*MIN,0,15*MIN,6*MIN,180*MIN,"moving",List.of(neighbour()),false);assertEquals(180*MIN,r.start());assertFalse(r.aligned());}
}
