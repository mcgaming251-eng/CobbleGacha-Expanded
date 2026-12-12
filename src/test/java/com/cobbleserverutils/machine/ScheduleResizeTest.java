package com.cobbleserverutils.machine;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class ScheduleResizeTest {
    private static final long H=SchedulePlan.HOUR,M=60_000;
    private ScheduleSnap.Length resize(long start,long duration,long delta){return ScheduleSnap.resize(start,duration,delta,15*M,10*M,"a",List.of(),false);}
    @Test void expandingChangesOnlyLength(){assertEquals(7*H,resize(2*H,5*H,2*H).duration());}
    @Test void shrinkingChangesOnlyLength(){assertEquals(3*H,resize(2*H,5*H,-2*H).duration());}
    @Test void smallMotionPreservesOffGridOriginalLength(){assertEquals(2*H+7*M,resize(2*H+3*M,2*H+7*M,M).duration());}
    @Test void minimumLengthCannotBecomeZeroOrNegative(){assertEquals(M,resize(2*H,5*H,-20*H).duration());}
    @Test void maximumLengthIsThirtyDays(){assertEquals(720*H,resize(2*H,5*H,900*H).duration());}
    @Test void endSnapsExactlyToNeighbourStart(){var e=new SchedulePlan.Entry();e.banner="b";e.start=9*H+7*M;var r=ScheduleSnap.resize(2*H,5*H,2*H,15*M,10*M,"a",List.of(e),false);assertTrue(r.aligned());assertEquals(7*H+7*M,r.duration());}
    @Test void verticalMoveCanKeepAnOffGridStart(){var r=ScheduleSnap.resolve(2*H+7*M,3*H,2*H+7*M,15*M,10*M,0,"a",List.of(),true);assertEquals(2*H+7*M,r.start());}
    @Test void trackBoundariesMatchPaintedIntegerRows(){assertEquals(0,ScheduleSnap.track(281.9,185,390,4,0));assertEquals(1,ScheduleSnap.track(282,185,390,4,0));assertEquals(1,ScheduleSnap.track(378.9,185,390,4,0));assertEquals(2,ScheduleSnap.track(379,185,390,4,0));assertEquals(3,ScheduleSnap.track(574,185,390,4,0));}
    @Test void scrolledTracksKeepTheirVisibleMapping(){assertEquals(2,ScheduleSnap.track(200,185,390,4,2));assertEquals(5,ScheduleSnap.track(574,185,390,4,2));}
}
