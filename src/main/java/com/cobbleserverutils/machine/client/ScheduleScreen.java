package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.cobbleserverutils.client.BackgroundClient39;
import java.time.*;
import java.time.format.*;
import java.util.*;

/** Local plans, reusable templates and live schedules have separate workspaces. */
public final class ScheduleScreen extends AdminScreenBase {
    private static final long HOUR=SchedulePlan.HOUR;
    private static final int INK=NeonSkin.BODY,MUTED=NeonSkin.LABEL,TEAL=NeonSkin.Tone.MINT.color,GOLD=NeonSkin.Tone.GOLD.color;
    private static final DateTimeFormatter INPUT=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC),DAY=DateTimeFormatter.ofPattern("EEE dd",Locale.ROOT).withZone(ZoneOffset.UTC),DATE=DateTimeFormatter.ofPattern("dd MMM uuuu",Locale.ROOT).withZone(ZoneOffset.UTC);
    private BannerSchedule.View view=new BannerSchedule.View();
    private SchedulePlan.Draft draft=new SchedulePlan.Draft(),calendarBackup,preview;
    private int tab,laneOffset,browserOffset,presetOffset,modal,browserFilter;
    private long base=today(),span=24*HOUR;
    private double ox,oy;
    private String selected="",query="",startText="",durationText="24",presetName="",previewName="",pending="",pendingRevision="",browserPurpose="add";
    private EditBox search,startField,durationField,presetField,slotsField,rotationField,upcomingField;
    private boolean dirty,backupDirty,editingPreset;
    private final Set<String> chosen=new LinkedHashSet<>();
    private String dragSource="",dragging="",scrollbar="";private double dragX,dragY,pressX,pressY;private int dragLane;private long dragStart,dragDuration;private int dragButton,dragOriginalLane;private boolean resizing,moved;
    private record Hit(int x,int y,int w,int h,String id,String kind){boolean inside(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
    private final List<Hit> hits=new ArrayList<>();
    private final MenuHelp dynamicHelp=new MenuHelp();
    private int previewLaneOffset;
    private final Button[] availabilityFilters=new Button[3];
    private final Map<String,String> artworkTokens=new LinkedHashMap<>();
    private SchedulePlan.Entry dragPreview;
    private boolean dragValid,dragAligned;
    private long dragGuide;
    private String dragProblem="";
    private int mouseA,mouseB;
    public ScheduleScreen(Screen parent){super("BANNER SCHEDULE",parent);}
    private static long today(){return LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli();}
    private static SchedulePlan.Draft copy(SchedulePlan.Draft d){return MachineWire.JSON.fromJson(MachineWire.JSON.toJson(d),SchedulePlan.Draft.class);}
    public static void open(){var mc=Minecraft.getInstance();var s=new ScheduleScreen(mc.screen);mc.setScreen(s);s.request("SCHEDULE_OPEN");}
    @Override protected void init(){scale=Math.min(width/1120.0,height/700.0);w=1120;h=700;ox=(width/scale-w)/2;oy=(height/scale-h)/2;clearWidgets();help.clear();hits.clear();search=startField=durationField=presetField=slotsField=rotationField=upcomingField=null;layout();}
    public void update(MachineWire.View response){
        waiting=false;String action=pending,revision=pendingRevision;pending="";message=response.message==null?"":response.message;
        if(response.schedule!=null){view=response.schedule;
            if(action.equals("SCHEDULE_PRESET_PREVIEW")){preview=view.presetPreview==null?null:copy(view.presetPreview);previewName=view.previewName;previewLaneOffset=0;}
            else if(action.equals("SCHEDULE_PRESET_SAVE")){restoreCalendar();tab=2;preview=null;previewName="";if(draft.revision.equals(revision))draft.revision=view.draft.revision;}
            else if(action.equals("SCHEDULE_PRESET_DELETE")){draft.revision=view.draft.revision;preview=null;previewName="";presetName="";modal=0;}
            // Stopping happens at once and keeps any unpublished edits.
            else if(action.equals("SCHEDULE_STOP")){modal=0;if(!dirty)draft=copy(view.draft);else if(draft.revision.equals(revision))draft.revision=view.draft.revision;}
            else if(action.equals("SCHEDULE_CAPTURE")){draft=copy(view.draft);beginPreset(false);modal=0;}
            else {draft=copy(view.draft);dirty=action.equals("SCHEDULE_PRESET_LOAD");modal=0;if(action.equals("SCHEDULE_PRESET_LOAD")){tab=0;focusPlan();}}
        }init();
    }
    private String name(String id){return view.banners.stream().filter(b->b.id.equals(id)).map(b->b.name).findFirst().orElse(id);}
    private String mode(String id){return draft.modes.getOrDefault(id,view.banners.stream().filter(b->b.id.equals(id)).map(b->b.mode).findFirst().orElse("DRAFT"));}
    private static String modeLabel(String value){return switch(value){case "AUTO"->"Automatic";case "MANUAL"->"Scheduled";default->"Draft";};}
    private SchedulePlan.Entry entry(String id){return draft.entries.stream().filter(e->e.banner.equals(id)).findFirst().orElse(null);}
    private void select(String id){selected=id;var e=entry(id);if(e==null&&!editingPreset)e=view.automatic.stream().filter(c->c.banner.equals(id)).findFirst().orElse(null);if(e!=null){startText=INPUT.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(e.start),ZoneOffset.UTC));durationText=number(e.duration/(double)HOUR);dragLane=e.lane;}else{startText=INPUT.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(Math.max(base+9*HOUR,(System.currentTimeMillis()/900_000+2)*900_000)),ZoneOffset.UTC));durationText=number(draft.duration/(double)HOUR);dragLane=0;}}
    private static String number(double n){return n==(long)n?Long.toString((long)n):Double.toString(n);}
    private void remember(){if(search!=null)query=search.getValue();if(startField!=null)startText=startField.getValue();if(durationField!=null)durationText=durationField.getValue();if(presetField!=null)presetName=presetField.getValue();}
    private boolean settings(){remember();if(slotsField==null)return true;try{int slots=Integer.parseInt(slotsField.getValue()),up=Integer.parseInt(upcomingField.getValue());long hours=Long.parseLong(rotationField.getValue());if(slots<1||slots>12||up<0||up>30||hours<1||hours>720)throw new IllegalArgumentException();if(draft.slots!=slots||draft.upcoming!=up||draft.duration!=hours*HOUR)dirty=true;draft.slots=slots;draft.upcoming=up;draft.duration=hours*HOUR;return true;}catch(Exception e){message="Use 1 to 12 active banners, 1 to 720 hours, and 0 to 30 upcoming banners.";return false;}}
    private void request(String action){if(waiting||!settings())return;var r=new MachineWire.Request();r.action=action;r.schedule=copy(draft);r.query=action.equals("SCHEDULE_STOP")?selected:presetName;if(action.equals("SCHEDULE_PRESET_SAVE"))r.schedule.entries=SchedulePlan.rebase(r.schedule.entries,System.currentTimeMillis()+120_000);if(MachineWire.JSON.toJson(r).length()>15000){message="This schedule is too large. Save fewer cards in one update.";return;}pending=action;pendingRevision=draft.revision;waiting=true;sent=System.currentTimeMillis();MachineScreen.sender.accept(r);}
    private void navigate(int page){if(!settings())return;tab=page;modal=0;message="";init();}
    private Button action(int x,int y,int width,String label,boolean primary,String hint,Runnable task){
        var b=addRenderableWidget(new Button(x,y,width,28,Component.literal(label),v->{if(!waiting){remember();task.run();}},s->s.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                NeonSkin.button(g,getX(),getY(),getWidth(),getHeight(),getMessage().getString(),primary?NeonSkin.Tone.MINT:NeonSkin.tone(getMessage().getString()),!waiting,isHoveredOrFocused());
            }
        });help.add(b,label,hint);return b;
    }
    private void act(int x,int y,int width,String label,Runnable task){action(x,y,width,label,false,MenuHelp.describe(label),task);}
    /** One of several options: the chosen one is lit, the others stay plain whatever their label says. */
    private Button choice(int x,int y,int width,String label,boolean on,String hint,Runnable task){
        var b=addRenderableWidget(new Button(x,y,width,28,Component.literal(label),v->{if(!waiting){remember();task.run();}},s->s.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                String text=getMessage().getString();
                if(on){NeonSkin.button(g,getX(),getY(),getWidth(),getHeight(),"> "+text,!waiting,isHoveredOrFocused());return;}
                NeonSkin.frame(g,getX(),getY(),getWidth(),getHeight(),NeonSkin.Tone.ICE,!waiting,isHoveredOrFocused(),false);
                text=font.plainSubstrByWidth(text,getWidth()-14);
                g.drawString(font,text,getX()+(getWidth()-font.width(text))/2,getY()+(getHeight()-7)/2,waiting?NeonSkin.OFF:isHoveredOrFocused()?INK:MUTED,false);
            }
        });help.add(b,label,hint);return b;
    }
    private void heading(GuiGraphics g,String title,int x,int y){
        NeonSkin.title(g,title,x,y-4,1.5f);
    }
    private void line(GuiGraphics g,int x,int y,int width){NeonSkin.rule(g,x,y,width);}
    private void section(GuiGraphics g,int x,int y,int width,int height){if(height<100)NeonSkin.card(g,x,y,width,height,NeonSkin.Tone.ICE);else NeonSkin.panel(g,x,y,width,height);}
    @Override protected void layout(){
        if(modal>0){modalLayout();return;}
        if(editingPreset){presetField=field(192,80,570,presetName,48,"Preset name","Give this reusable lineup a name. Saving an existing name replaces that preset.");act(192,650,130,"Cancel",()->{remember();restoreCalendar();tab=2;init();});action(896,650,202,"Save preset",true,"Save this lineup without changing the live server schedule.",()->request("SCHEDULE_PRESET_SAVE"));calendarLayout();return;}
        choice(26,122,126,"Calendar",tab==0,"Plan when your banners run.",()->navigate(0));choice(26,162,126,"Rotation",tab==1,"Choose how automatic banners fill available places.",()->navigate(1));choice(26,202,126,"Presets",tab==2,"Preview, edit and reuse saved lineups.",()->navigate(2));act(26,650,126,"Back",this::onClose);
        if(tab==0)calendarLayout();else if(tab==1)rotationLayout();else libraryLayout();
        if(tab!=2){act(192,650,156,"Discard edits",()->{modal=6;init();});action(896,650,202,"Review changes",true,"Review your staged schedule and settings before publishing them.",()->{if(settings()){modal=4;init();}});}
    }
    private void calendarLayout(){act(192,119,32,"<",()->{base-=span;init();});act(230,119,32,">",()->{base+=span;init();});act(270,119,80,"Today",()->{base=today();init();});choice(758,119,65,"Day",span==24*HOUR,"Show one day. Drag in fifteen-minute steps; hold Shift for minute precision.",()->{span=24*HOUR;init();});choice(828,119,65,"Week",span==168*HOUR,"Show seven days. Drag in hourly steps; hold Shift for fifteen-minute precision.",()->{span=168*HOUR;init();});action(906,119,192,"Add banner",true,"Browse your saved banners and choose one to schedule.",()->openBrowser("add"));}
    private void rotationLayout(){
        choice(870,136,92,"Enabled",draft.enabled,"Fill unused places with automatic banners.",()->{if(settings()){draft.enabled=true;dirty=true;init();}});choice(970,136,110,"Disabled",!draft.enabled,"Only explicitly scheduled banners will start.",()->{if(settings()){draft.enabled=false;dirty=true;init();}});
        slotsField=field(950,221,130,""+draft.slots,2,"Active banners","Maximum limited banners running together. Permanent banners do not count. Range 1 to 12.");rotationField=field(950,299,130,""+(draft.duration/HOUR),4,"Rotation duration","Hours before an automatic lineup changes. Explicit cards use their own duration. Range 1 to 720.");upcomingField=field(950,377,130,""+draft.upcoming,2,"Upcoming banners","Future automatic banners players can preview. Range 0 to 30. This does not change the active limit.");
        choice(790,454,140,"Run when free",draft.catchUp,"Give a delayed banner its full duration when a place becomes free.",()->{if(settings()){draft.catchUp=true;dirty=true;init();}});choice(940,454,140,"Keep end time",!draft.catchUp,"Keep the original end time. Skip a banner if its entire time window has passed.",()->{if(settings()){draft.catchUp=false;dirty=true;init();}});act(876,555,204,"Manage banners",()->{if(settings())openBrowser("availability");});
    }
    private void libraryLayout(){action(906,80,192,"Create preset",true,"Start with current edits, capture the server lineup, or build a new lineup.",()->{modal=3;init();});if(preview!=null){act(518,555,150,"Edit copy",()->{calendarBackup=copy(draft);backupDirty=dirty;draft=copy(preview);draft.revision=calendarBackup.revision;editingPreset=true;dirty=false;modal=0;focusPlan();init();});action(866,555,210,"Use this schedule",true,"Copy this preview into your calendar. Use its rotation settings and keep current banner availability. Nothing goes live until you publish.",()->{var next=copy(preview);next.revision=draft.revision;next.modes=new LinkedHashMap<>(draft.modes);next.entries=SchedulePlan.rebase(preview.entries,System.currentTimeMillis()+300_000);draft=next;dirty=true;tab=0;focusPlan();message="Preset added to the calendar. Review the lineup before publishing.";init();});act(682,555,150,"Delete preset",()->{modal=5;init();});}}
    private void openBrowser(String purpose){remember();browserPurpose=purpose;modal=1;browserOffset=0;query="";chosen.clear();init();}
    private List<BannerSchedule.Banner> filtered(){return filtered(browserFilter);}
    private List<BannerSchedule.Banner> filtered(int filter){String f=search==null?query:search.getValue();return view.banners.stream().filter(b->(b.name+" "+b.id).toLowerCase(Locale.ROOT).contains(f.toLowerCase(Locale.ROOT))).filter(b->filter==0||filter==1&&!mode(b.id).equals("DRAFT")||filter==2&&mode(b.id).equals("DRAFT")).toList();}
    private void beginPreset(boolean empty){if(calendarBackup==null){calendarBackup=copy(draft);backupDirty=dirty;}if(empty){draft=copy(calendarBackup);draft.entries.clear();}else draft=copy(draft);draft.entries=SchedulePlan.rebase(draft.entries,System.currentTimeMillis()+300_000);editingPreset=true;dirty=false;presetName="";modal=0;focusPlan();init();}
    private void restoreCalendar(){if(calendarBackup!=null){draft=calendarBackup;calendarBackup=null;dirty=backupDirty;}editingPreset=false;modal=0;}
    private void focusPlan(){base=draft.entries.stream().mapToLong(e->e.start).min().orElse(today())/(24*HOUR)*(24*HOUR);long end=draft.entries.stream().mapToLong(SchedulePlan.Entry::end).max().orElse(base);span=end-base>24*HOUR?168*HOUR:24*HOUR;laneOffset=0;}
    private void modalLayout(){
        if(modal==1){search=field(240,160,366,query,80,"Find banners","Search by banner name or ID. Scroll to browse more banners.");search.setHint(Component.literal("Find a banner..."));search.setResponder(s->{query=s;browserOffset=0;});availabilityFilters[0]=choice(626,155,132,"All ("+filtered(0).size()+")",browserFilter==0,"Show every saved banner.",()->{remember();browserFilter=0;browserOffset=0;init();});availabilityFilters[1]=choice(770,155,132,"Ready ("+filtered(1).size()+")",browserFilter==1,"Show banners that can run.",()->{remember();browserFilter=1;browserOffset=0;init();});availabilityFilters[2]=choice(914,155,132,"Drafts ("+filtered(2).size()+")",browserFilter==2,"Show unfinished banners.",()->{remember();browserFilter=2;browserOffset=0;init();});act(956,104,90,"Close",()->{remember();modal=0;init();});
            if(browserPurpose.equals("availability")){action(554,552,150,"Draft",false,"Selected banners stay hidden and cannot start.",()->setModes("DRAFT"));action(716,552,150,"Scheduled",false,"Selected banners run only when started or explicitly scheduled.",()->setModes("MANUAL"));action(878,552,168,"Automatic",false,"Selected banners can also fill unused places.",()->setModes("AUTO"));}else action(846,552,200,"Schedule selected",true,"Set a start time and duration for your selected banner.",()->{if(chosen.isEmpty()){message="Choose a banner first.";return;}select(chosen.iterator().next());modal=2;init();});
        }else if(modal==2){startField=field(360,278,400,startText,16,"Start time in UTC","Use YYYY-MM-DD HH:MM. Example: 2026-12-01 18:00.");durationField=field(360,351,180,durationText,8,"Duration in hours","Decimals are allowed, such as 0.5 for thirty minutes.");act(560,345,48,"-",()->{remember();dragLane=Math.max(0,dragLane-1);init();});act(712,345,48,"+",()->{remember();dragLane=Math.min(draft.slots-1,dragLane+1);init();});act(360,424,110,"Cancel",()->{modal=0;init();});if(entry(selected)!=null)act(482,424,110,"Remove",()->{draft.entries.removeIf(e->e.banner.equals(selected));dirty=true;modal=0;message="Banner removed from your plan.";init();});action(608,424,152,"Save card",true,"Update your plan. Publishing is a separate step.",()->{remember();try{place(selected,LocalDateTime.parse(startText,INPUT).toInstant(ZoneOffset.UTC).toEpochMilli(),dragLane);modal=0;init();}catch(Exception e){message=e instanceof DateTimeParseException?"Enter a valid UTC date and time: YYYY-MM-DD HH:MM.":e.getMessage();}});
        }else if(modal==3){action(340,265,440,"Current edits",true,"Use the cards and settings in your working calendar.",()->beginPreset(false));act(340,320,440,"Capture server lineup",()->{calendarBackup=copy(draft);backupDirty=dirty;request("SCHEDULE_CAPTURE");});act(340,375,440,"Empty schedule",()->beginPreset(true));act(340,445,110,"Cancel",()->{modal=0;init();});
        }else if(modal==4){act(340,432,150,"Keep editing",()->{modal=0;init();});action(550,432,230,"Publish schedule",true,"Publish the cards, rotation settings and availability changes in this review.",()->request("SCHEDULE_APPLY"));
        }else if(modal==5){act(340,375,160,"Cancel",()->{modal=0;init();});action(550,375,230,"Delete preset",false,"Remove only this template. The server schedule is unchanged.",()->request("SCHEDULE_PRESET_DELETE"));
        }else if(modal==6){act(340,375,160,"Keep editing",()->{modal=0;init();});action(550,375,230,"Reload schedule",false,"Replace your local edits with the server's current settings.",()->request("SCHEDULE_OPEN"));
        }else if(modal==7){act(340,375,160,"Keep running",()->{modal=0;init();});action(550,375,230,"Stop banner",false,"End this banner now for every player.",()->request("SCHEDULE_STOP"));}
    }
    private void setModes(String value){if(chosen.isEmpty()){message="Select one or more banners first.";return;}for(String id:chosen)draft.modes.put(id,value);dirty=true;message=chosen.size()+" banners set to "+modeLabel(value).toLowerCase(Locale.ROOT)+". Publish to apply.";init();}
    private void place(String banner,long time,int lane){if(banner.isBlank())throw new IllegalArgumentException("Choose a banner first.");if(mode(banner).equals("DRAFT")&&!editingPreset)throw new IllegalArgumentException("This banner is a draft. Set it to Scheduled or Automatic in Rotation first.");double hours;try{hours=Double.parseDouble(durationText);if(!Double.isFinite(hours))throw new NumberFormatException();}catch(Exception e){throw new IllegalArgumentException("Enter a duration in hours, such as 24 or 0.5.");}var next=copy(draft);next.entries.removeIf(e->e.banner.equals(banner));var e=new SchedulePlan.Entry();e.banner=banner;e.start=time;e.duration=(long)(hours*HOUR);e.lane=lane;next.entries.add(e);var modes=new LinkedHashMap<String,String>();for(var b:view.banners)modes.put(b.id,b.mode);modes.putAll(next.modes);if(editingPreset)modes.replaceAll((id,m)->m.equals("DRAFT")?"MANUAL":m);SchedulePlan.validate(next,System.currentTimeMillis(),modes.keySet(),modes,editingPreset?List.of():view.running.stream().filter(r->!modes.getOrDefault(r.banner,"AUTO").equals("DRAFT")).toList());draft=next;dirty=true;select(banner);message="Card updated in your plan.";}
    private void artwork(GuiGraphics g,String id,int x,int y,int width,int height){artwork(g,id,x,y,width,height,0x80102130);}
    private void artwork(GuiGraphics g,String id,int x,int y,int width,int height,int veil){
        if(width<1||height<1)return;
        String texture=view.banners.stream().filter(b->b.id.equals(id)).map(b->b.texture==null?"":b.texture).findFirst().orElse("");
        if(texture.isBlank())return;
        if(artworkTokens.size()>=128&&!artworkTokens.containsKey(texture))artworkTokens.remove(artworkTokens.keySet().iterator().next());
        String token=artworkTokens.computeIfAbsent(texture,ScheduleBackground::thumbnail);
        if(token.isBlank())return;
        // Reuse the existing crop, upload and preset renderer; never parse a settings token as an ID.
        var matrix=g.pose().last().pose();
        var first=matrix.transformPosition(new org.joml.Vector3f(x,y,0));
        var last=matrix.transformPosition(new org.joml.Vector3f(x+width,y+height,0));
        int left=(int)Math.ceil(Math.min(first.x,last.x)),top=(int)Math.ceil(Math.min(first.y,last.y));
        int right=(int)Math.floor(Math.max(first.x,last.x)),bottom=(int)Math.floor(Math.max(first.y,last.y));
        if(right<=left||bottom<=top)return;
        // A tight outer clip keeps image and veil on identical pixels at fractional GUI scales.
        g.enableScissor(left,top,right,bottom);
        try{BackgroundClient39.legacy(g,token,x,y,width,height);g.fill(x,y,x+width,y+height,veil);g.flush();}
        finally{g.disableScissor();}
    }
    @Override protected void draw(GuiGraphics g){
        String atmosphere=!dragging.isBlank()?dragging:!selected.isBlank()?selected:draft.entries.isEmpty()?"":draft.entries.getFirst().banner;
        artwork(g,atmosphere,192,18,906,88,0xde102333);
        NeonSkin.panel(g,18,18,146,620);NeonSkin.heading(g,"CobbleGacha",30,37);text(g,"Server tools",30,57,MUTED,124);line(g,30,88,110);heading(g,editingPreset?"Preset editor":tab==0?"Banner calendar":tab==1?"Automatic rotation":"Saved schedules",192,32);text(g,editingPreset?"Build a reusable lineup. Drag cards to change their timing.":tab==0?"Plan your lineup, then publish when it is ready.":tab==1?"Set the rhythm of your banner rotation.":"Choose a lineup to preview before using it.",192,57,MUTED,840);if(!editingPreset)text(g,dirty?"Unpublished edits":"Server schedule",918,39,dirty?GOLD:TEAL,180);line(g,192,106,906);
        if(editingPreset||tab==0)drawCalendar(g,draft,192,185,906,390,base,span,true);else if(tab==1)drawRotation(g);else drawLibrary(g);
        if(editingPreset){text(g,"Preset name",192,69,MUTED,570);text(g,"Only this reusable lineup is saved. Your server stays unchanged.",350,659,MUTED,510);}else if(tab!=2)text(g,"Changes stay private until you publish.",370,659,MUTED,485);
        if((tab==0||editingPreset)&&modal==0){text(g,DATE.format(Instant.ofEpochMilli(base))+(span>24*HOUR?"  to  "+DATE.format(Instant.ofEpochMilli(base+span-1)):""),365,129,INK,370);text(g,"UTC",1060,164,MUTED,38);text(g,"Left-drag to move. Right-drag to change length. Shift gives fine control.",192,596,MUTED,635);text(g,draft.entries.size()+" planned",975,596,TEAL,120);}if(modal>0)drawModal(g);
    }
    private void drawRotation(GuiGraphics g){section(g,192,120,906,400);String[] labels={"Automatic rotation","Active banner limit","Rotation duration","Upcoming banners","Delayed starts"};String[] descriptions={"Use ready banners to fill places between scheduled events.","Limited banners that can run at the same time.","Hours each automatic lineup stays active.","Future automatic banners shown to players.","What happens when a scheduled start is delayed."};int[] ys={144,222,300,378,462};for(int i=0;i<labels.length;i++){text(g,labels[i],214,ys[i],INK,500);text(g,descriptions[i],214,ys[i]+19,MUTED,540);if(i<4)line(g,214,ys[i]+52,862);}section(g,192,536,906,74);text(g,"Banner availability",214,550,GOLD,550);text(g,"Keep drafts private. Choose which banners can run automatically.",214,574,MUTED,630);}
    private void drawCalendar(GuiGraphics g,SchedulePlan.Draft plan,int x,int y,int width,int height,long from,long window,boolean interactive){int rows=Math.min(4,plan.slots),rowH=height/rows,columns=window==24*HOUR?8:7;if(interactive)laneOffset=Math.clamp(laneOffset,0,Math.max(0,plan.slots-rows));int offset=interactive?laneOffset:Math.clamp(previewLaneOffset,0,Math.max(0,plan.slots-rows));for(int col=0;col<columns;col++)text(g,(window==24*HOUR?TIME:DAY).format(Instant.ofEpochMilli(from+col*(window/columns))),x+col*width/columns+8,y-20,MUTED,width/columns-12);for(int row=0;row<rows;row++){int yy=y+row*rowH;g.fill(x,yy,x+width,yy+rowH-1,row%2==0?0xd008152b:0xd00b1b35);text(g,"Track "+(offset+row+1),x+8,yy+7,NeonSkin.LABEL,80);for(int col=0;col<=columns;col++){int xx=x+col*width/columns;g.fill(xx,yy,xx+1,yy+rowH-1,NeonSkin.RULE);}}
        if(interactive&&!editingPreset){for(var e:view.automatic)if(plan.enabled&&mode(e.banner).equals("AUTO")&&plan.entries.stream().noneMatch(c->c.banner.equals(e.banner)||(c.lane==e.lane&&c.start<e.end()&&e.start<c.end())))calendarCard(g,e,x,y,width,rowH,rows,offset,from,window,"auto",true);for(var e:view.live)calendarCard(g,e,x,y,width,rowH,rows,offset,from,window,"live",true);for(var e:view.running)if(!mode(e.banner).equals("DRAFT"))calendarCard(g,e,x,y,width,rowH,rows,offset,from,window,"live",true);}for(var e:plan.entries)calendarCard(g,e,x,y,width,rowH,rows,offset,from,window,"plan",interactive);
        if(interactive){long now=System.currentTimeMillis();if(now>=from&&now<from+window){int xx=x+(int)((now-from)*width/window);g.fill(xx,y,xx+1,y+height,GOLD);}if(plan.slots>rows)scrollbar(g,1102,y,height,plan.slots,rows,laneOffset,"tracks");if(dragging.isBlank()&&plan.entries.isEmpty()&&(editingPreset||view.automatic.isEmpty())){text(g,"Your calendar is ready",x+width/2-100,y+height/2-14,INK,220);text(g,"Choose Add banner to plan your first event.",x+width/2-170,y+height/2+7,MUTED,350);}}
    }
    private void calendarCard(GuiGraphics g,SchedulePlan.Entry e,int x,int y,int width,int rowH,int rows,int offset,long from,long window,String kind,boolean interactive){
        if(e.lane<offset||e.lane>=offset+rows||e.end()<=from||e.start>=from+window)return;
        boolean ghost=kind.startsWith("drag");
        if(!ghost&&interactive&&moved&&e.banner.equals(dragging)&&!kind.equals("live"))return;
        int left=x+(int)(Math.max(0,e.start-from)*width/window),right=x+(int)(Math.min(window,e.end()-from)*width/window);
        right=Math.min(x+width,Math.max(left+8,right));
        int top=y+(e.lane-offset)*rowH+24,bottom=y+(e.lane-offset+1)*rowH-8;
        NeonSkin.Tone[] tones={NeonSkin.Tone.ICE,NeonSkin.Tone.VIOLET};
        // Running banners are mint, the automatic forecast is gold and planned cards are ice or violet.
        NeonSkin.Tone tone=ghost?(dragValid?NeonSkin.Tone.MINT:NeonSkin.Tone.RED):kind.equals("live")?NeonSkin.Tone.MINT:kind.equals("auto")?NeonSkin.Tone.GOLD:tones[Math.floorMod(e.banner.hashCode(),2)];
        NeonSkin.row(g,left+2,top,right-left-4,bottom-top,tone,ghost);
        artwork(g,e.banner,left+6,top+2,Math.max(1,right-left-10),bottom-top-4,ghost?0x7506132b:0xa906132b);
        if(ghost)g.fill(left+3,top+1,right-3,bottom,dragValid?0x182fdfb2:0x558d1835);
        g.renderOutline(left+2,top,right-left-4,bottom-top,tone.color&0x70ffffff);
        if(right-left>75){text(g,name(e.banner),left+12,top+11,INK,right-left-24);if(bottom-top>37)text(g,TIME.format(Instant.ofEpochMilli(e.start))+" - "+TIME.format(Instant.ofEpochMilli(e.end())),left+12,top+29,INK,right-left-24);}
        if(!ghost){if(interactive)hits.add(new Hit(left,top,right-left,bottom-top,e.banner,kind));
            if(interactive&&kind.equals("live")&&right-left>130&&bottom-top>=62){int bx=left+12,by=top+43;NeonSkin.button(g,bx,by,104,bottom-top>80?22:18,"Stop banner",!waiting,modal==0&&mouseA>=left&&mouseA<right&&mouseB>=top&&mouseB<bottom);}
            dynamicHelp.add(left,top,right-left,bottom-top,name(e.banner),(kind.equals("live")?"Running now. Click to stop this banner.":kind.equals("auto")?"Automatic forecast. Drag to make this a fixed event.":"Left-drag to move without changing duration. Right-drag to shorten or extend while keeping the start fixed. Hold Shift for fine control.")+" Starts "+INPUT.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(e.start),ZoneOffset.UTC))+" UTC. Duration: "+number(e.duration/(double)HOUR)+" hours.");}
    }
    /** The same candidate drives the ghost, validation and final drop. */
    private void updateDrag(double a,double b){
        var previous=dragPreview;boolean wasAligned=dragAligned;long previousGuide=dragGuide;
        dragPreview=null;dragProblem="";dragValid=false;dragAligned=false;
        if(!resizing&&(a<192||a>=1098||b<185||b>=575))return;
        int rows=Math.min(4,draft.slots),lane=resizing?dragOriginalLane:ScheduleSnap.track(b,185,390,rows,laneOffset);
        boolean fine=Screen.hasShiftDown();long grid=fine?(span==24*HOUR?60_000:900_000):(span==24*HOUR?900_000:HOUR);
        var neighbours=new ArrayList<>(draft.entries);if(!editingPreset){neighbours.addAll(view.running);neighbours.addAll(view.automatic);}
        long tolerance=Math.max(60_000,span*10/906),earliest=(System.currentTimeMillis()/60_000+1)*60_000;
        var card=new SchedulePlan.Entry();card.banner=dragging;card.lane=lane;
        if(resizing){
            long delta=(long)((a-pressX)*span/906);
            var size=ScheduleSnap.resize(dragStart,dragDuration,delta,grid,tolerance,dragging,neighbours,fine);
            card.start=dragStart;card.duration=size.duration();dragGuide=size.guide();dragAligned=size.aligned();
            if(!fine&&wasAligned&&previous!=null&&Math.abs(dragStart+dragDuration+delta-previous.end())<=tolerance*3/2){card.duration=previous.duration;dragGuide=previousGuide;dragAligned=true;}
        }else{
            boolean palette=dragSource.equals("browser");
            long raw=palette?base+(long)((a-192)*span/906):dragStart+(long)((a-pressX)*span/906);
            boolean verticalOnly=!palette&&Math.abs(a-pressX)<3;
            var snap=ScheduleSnap.resolve(raw,dragDuration,palette?base:dragStart,grid,tolerance,earliest,dragging,neighbours,fine||verticalOnly);
            card.start=snap.start();card.duration=dragDuration;dragGuide=snap.guide();dragAligned=snap.aligned();
            if(!fine&&!verticalOnly&&wasAligned&&previous!=null&&Math.abs(raw-previous.start)<=tolerance*3/2){card.start=previous.start;dragGuide=previousGuide;dragAligned=true;}
        }
        dragPreview=card;
        try{proposed(card);dragValid=true;}catch(IllegalArgumentException e){dragProblem=e.getMessage().replace("lane","track");}
    }
    private SchedulePlan.Draft proposed(SchedulePlan.Entry card){
        if(mode(card.banner).equals("DRAFT")&&!editingPreset)throw new IllegalArgumentException("This banner is a draft. Set it to Scheduled or Automatic in Rotation first.");
        var next=copy(draft);next.entries.removeIf(e->e.banner.equals(card.banner));next.entries.add(card);
        var modes=new LinkedHashMap<String,String>();for(var b:view.banners)modes.put(b.id,b.mode);modes.putAll(next.modes);
        if(editingPreset)modes.replaceAll((id,m)->m.equals("DRAFT")?"MANUAL":m);
        SchedulePlan.validate(next,System.currentTimeMillis(),modes.keySet(),modes,editingPreset?List.of():view.running.stream().filter(r->!modes.getOrDefault(r.banner,"AUTO").equals("DRAFT")).toList());return next;
    }
    private void drawDrag(GuiGraphics g){
        if(dragPreview!=null){
            int rowH=390/Math.min(4,draft.slots);int row=dragPreview.lane-laneOffset;
            g.fill(192,185+row*rowH,1098,185+(row+1)*rowH,dragValid?0x163fbea1:0x205f182e);
            calendarCard(g,dragPreview,192,185,906,rowH,Math.min(4,draft.slots),laneOffset,base,span,dragValid?"drag-ok":"drag-error",false);
            if(dragAligned){int xx=192+(int)((dragGuide-base)*906/span);if(xx>=192&&xx<1098){for(int yy=185;yy<575;yy+=8)g.fill(xx,yy,xx+1,Math.min(yy+5,575),GOLD);int labelX=Math.clamp(xx-32,194,1020);g.fill(labelX,171,labelX+70,184,0xff07101f);text(g,"Aligned",labelX+10,174,GOLD,60);}}
            String hint=dragValid?(resizing?"Length: "+number(dragPreview.duration/(double)HOUR)+" hours. ":"")+(dragAligned?"Edges aligned. ":"")+INPUT.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(dragPreview.start),ZoneOffset.UTC))+" to "+INPUT.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(dragPreview.end()),ZoneOffset.UTC))+" UTC   -   Track "+(dragPreview.lane+1):dragProblem;
            NeonSkin.popup(g,192,584,906,34,dragValid?NeonSkin.Tone.MINT:NeonSkin.Tone.RED);text(g,hint,202,597,dragValid?TEAL:NeonSkin.Tone.RED.color,880);
        }else{
            int xx=Math.clamp((int)dragX-40,20,850),yy=Math.clamp((int)dragY-22,20,560);
            NeonSkin.popup(g,xx,yy,248,62,NeonSkin.Tone.MINT);artwork(g,dragging,xx+3,yy+3,242,56,0x8006132b);text(g,name(dragging),xx+12,yy+12,INK,224);text(g,"Drop onto the calendar",xx+12,yy+37,MUTED,224);
        }
    }
    private void drawLibrary(GuiGraphics g){section(g,192,124,284,496);text(g,"Your presets",208,140,GOLD,240);presetOffset=Math.clamp(presetOffset,0,Math.max(0,view.presets.size()-8));for(int i=presetOffset;i<Math.min(view.presets.size(),presetOffset+8);i++){String title=view.presets.get(i);int yy=168+(i-presetOffset)*51;NeonSkin.row(g,204,yy,254,43,NeonSkin.Tone.ICE,title.equals(presetName));text(g,title,216,yy+16,INK,228);hits.add(new Hit(204,yy,254,43,title,"preset"));}scrollbar(g,464,168,408,view.presets.size(),8,presetOffset,"presets");if(view.presets.isEmpty()){text(g,"No saved schedules",208,187,INK,240);text(g,"Create your first lineup above.",208,210,MUTED,240);}section(g,498,124,600,496);if(preview==null){text(g,"A clear view before you load",522,279,GOLD,550);text(g,waiting?"Loading preview...":"Select a saved schedule to see its lineup here.",522,305,MUTED,550);return;}text(g,previewName,518,145,GOLD,560);text(g,preview.entries.size()+" banners     "+preview.slots+" parallel tracks",518,169,MUTED,560);long first=preview.entries.stream().mapToLong(e->e.start).min().orElse(today()),last=preview.entries.stream().mapToLong(SchedulePlan.Entry::end).max().orElse(first+24*HOUR);long window=Math.max(24*HOUR,last-first);drawCalendar(g,preview,518,221,548,268,first,window,false);scrollbar(g,1076,221,268,preview.slots,4,previewLaneOffset,"preview");text(g,"Preview only. Times move forward when you use this lineup.",518,510,MUTED,560);}
    private void drawModal(GuiGraphics g){g.fill(8,8,1112,692,0xd804091b);hits.clear();dynamicHelp.clear();if(modal==1){section(g,216,86,854,518);text(g,browserPurpose.equals("availability")?"Manage banner availability":"Choose a banner",240,112,GOLD,660);text(g,browserPurpose.equals("availability")?"Select banners, then choose how they can run.":"Browse your banners and choose one to add to the calendar.",240,136,MUTED,800);var list=filtered();String[] filterNames={"All","Ready","Drafts"};for(int i=0;i<3;i++)if(availabilityFilters[i]!=null)availabilityFilters[i].setMessage(Component.literal(filterNames[i]+" ("+filtered(i).size()+")"));int totalRows=(list.size()+2)/3;browserOffset=Math.clamp(browserOffset,0,Math.max(0,totalRows-4));for(int i=browserOffset*3;i<Math.min(list.size(),(browserOffset+4)*3);i++){var b=list.get(i);int slot=i-browserOffset*3,xx=240+(slot%3)*270,yy=204+(slot/3)*79;boolean on=chosen.contains(b.id);NeonSkin.row(g,xx,yy,258,69,on?NeonSkin.Tone.MINT:mode(b.id).equals("DRAFT")?NeonSkin.Tone.VIOLET:NeonSkin.Tone.ICE,on);artwork(g,b.id,xx+6,yy+3,249,63);if(on)g.renderOutline(xx,yy,258,69,TEAL);text(g,b.name,xx+12,yy+13,INK,234);text(g,modeLabel(mode(b.id)),xx+12,yy+35,mode(b.id).equals("DRAFT")?NeonSkin.Tone.VIOLET.color:TEAL,234);hits.add(new Hit(xx,yy,258,69,b.id,"browser"));dynamicHelp.add(xx,yy,258,69,b.name,"ID: "+b.id+". "+(browserPurpose.equals("availability")?"Click to select or deselect.":"Select to set its time, or drag it onto the calendar."));}scrollbar(g,1055,204,306,totalRows,4,browserOffset,"banners");text(g,list.size()+" shown    "+chosen.size()+" selected",240,563,MUTED,300);text(g,browserFilter==1?"Ready: Scheduled and Automatic banners can run.":browserFilter==2?"Drafts stay private until you change their availability.":"All includes drafts, scheduled banners and automatic banners.",240,590,MUTED,800);if(list.isEmpty())text(g,"No banners match your search.",240,236,MUTED,760);
        }else{int top=modal==2?195:205,height=modal==2?280:modal==4?275:modal==3?280:220;section(g,316,top,488,height);if(modal==2){text(g,name(selected),340,218,GOLD,440);text(g,"Start time",360,259,INK,400);text(g,"UTC",726,259,MUTED,34);text(g,"Duration in hours",360,328,INK,180);text(g,"Track",625,328,INK,80);text(g,""+(dragLane+1),652,356,TEAL,45);}else if(modal==3){text(g,"Create a schedule preset",340,228,GOLD,440);text(g,"Choose a starting point. Edit it before saving.",340,248,MUTED,440);}else if(modal==4){text(g,"Ready to publish?",340,230,GOLD,440);text(g,draft.entries.size()+" fixed events",340,269,INK,440);text(g,draft.slots+" banners active at once",340,294,INK,440);text(g,"Automatic rotation "+(draft.enabled?"enabled":"disabled"),340,319,INK,440);text(g,draft.modes.size()+" availability changes",340,344,INK,440);text(g,"This replaces the server's future schedule.",340,389,MUTED,440);}else if(modal==5){text(g,"Delete this preset?",340,236,GOLD,440);text(g,presetName,340,276,INK,440);text(g,"Your live schedule will stay unchanged.",340,309,MUTED,440);}else if(modal==7){text(g,"Stop this banner?",340,236,GOLD,440);text(g,name(selected),340,270,INK,440);text(g,"Players can no longer wish on it. This happens right away.",340,299,MUTED,440);text(g,view.draft.enabled?"Automatic rotation may start another banner in its place.":"Its place stays empty until another banner starts.",340,319,MUTED,440);text(g,"Your planned cards are not changed.",340,339,MUTED,440);}else{text(g,"Discard your unpublished edits?",340,236,GOLD,440);text(g,"Reloading replaces this plan with the server schedule.",340,282,MUTED,440);}}}
    private void scrollbar(GuiGraphics g,int x,int y,int height,int count,int visible,int offset,String id){if(count<=visible)return;int thumb=Math.max(22,height*visible/count),top=y+(height-thumb)*offset/(count-visible);NeonSkin.scrollbar(g,x,y,4,height,top,thumb);hits.add(new Hit(x-4,y,12,height,id,"scroll"));}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        NeonSkin.backdrop(g,width,height);g.pose().pushPose();g.pose().scale((float)scale,(float)scale,1);g.pose().translate(ox,oy,0);
        int a=(int)(mx/scale-ox),b=(int)(my/scale-oy);mouseA=a;mouseB=b;MachineTheme.panel(g,8,8,1104,684);hits.clear();dynamicHelp.clear();
        if(!dragging.isBlank()&&moved)updateDrag(dragX,dragY);
        draw(g);for(var child:children())if(child instanceof AbstractWidget widget)widget.render(g,a,b,dt);
        boolean activeDrag=!dragging.isBlank()&&moved;if(activeDrag)drawDrag(g);
        String status=waiting?"Waiting for the server...":message;if(!status.isBlank())text(g,status,192,625,GOLD,890);
        if(!activeDrag){help.draw(g,font,a,b,w,h);dynamicHelp.draw(g,font,a,b,w,h);}g.pose().popPose();
    }
    private double px(double x){return x/scale-ox;}private double py(double y){return y/scale-oy;}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(waiting||!dragging.isBlank())return true;double a=px(x),b=py(y);
        if(button==0||button==1)for(int i=hits.size()-1;i>=0;i--){
            var hit=hits.get(i);if(!hit.inside(a,b))continue;
            boolean calendar=hit.kind.equals("plan")||hit.kind.equals("auto");
            if(button==1&&!calendar)return true;
            if(hit.kind.equals("scroll")){scrollbar=hit.id;scrollTo(b);return true;}
            com.cobbleserverutils.client.GachaOptions.click();
            if(hit.kind.equals("preset")){presetName=hit.id;preview=null;previewName="";request("SCHEDULE_PRESET_PREVIEW");init();return true;}
            if(hit.kind.equals("live")){if(button==0){remember();selected=hit.id;modal=7;init();}return true;}
            if(hit.kind.equals("browser")&&browserPurpose.equals("availability")){if(!chosen.add(hit.id))chosen.remove(hit.id);return true;}
            select(hit.id);if(hit.kind.equals("browser")){chosen.clear();chosen.add(hit.id);}
            dragSource=hit.kind;var source=entry(hit.id);if(source==null)source=view.automatic.stream().filter(e->e.banner.equals(hit.id)).findFirst().orElse(null);
            resizing=button==1;dragButton=button;dragStart=source==null?base:source.start;dragDuration=source==null?draft.duration:source.duration;dragOriginalLane=source==null?0:source.lane;
            dragging=hit.id;dragX=pressX=a;dragY=pressY=b;moved=false;dragAligned=false;dragPreview=null;return true;
        }return super.mouseClicked(a*scale,b*scale,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        double a=px(x),b=py(y);if(!scrollbar.isBlank()){if(button==0)scrollTo(b);return true;}
        if(!dragging.isBlank()){
            if(button!=dragButton)return true;dragX=a;dragY=b;
            if((resizing?Math.abs(a-pressX):Math.abs(a-pressX)+Math.abs(b-pressY))>3){moved=true;if(modal==1){modal=0;init();}updateDrag(a,b);}return true;
        }return super.mouseDragged(a*scale,b*scale,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        double a=px(x),b=py(y);if(!dragging.isBlank()&&button!=dragButton)return true;if(dragging.isBlank()&&button!=0)return super.mouseReleased(a*scale,b*scale,button);if(!scrollbar.isBlank()){scrollbar="";return true;}
        if(!dragging.isBlank()){
            if(moved){
                // Keep the visible snap when GUI scaling rounds the release by a pixel.
                if((!resizing&&(a<192||a>=1098||b<185||b>=575))||dragPreview==null||Math.abs(a-dragX)>2||Math.abs(b-dragY)>2)updateDrag(a,b);
                if(dragPreview!=null){if(dragValid){try{draft=proposed(dragPreview);dirty=true;select(dragging);message=resizing?"Banner duration updated.":"Card moved in your plan.";}catch(IllegalArgumentException e){message=e.getMessage();}}else message=dragProblem;}else message="Move canceled. The original card was kept.";
            }
            else if(dragButton==0&&!dragSource.equals("browser"))modal=2;
            dragging="";dragPreview=null;resizing=false;moved=false;init();return true;
        }return super.mouseReleased(a*scale,b*scale,button);
    }
    private void scrollTo(double y){if(scrollbar.equals("banners")){int total=(filtered().size()+2)/3;browserOffset=(int)Math.round(Math.clamp((y-204)/306,0,1)*Math.max(0,total-4));}else if(scrollbar.equals("presets"))presetOffset=(int)Math.round(Math.clamp((y-168)/408,0,1)*Math.max(0,view.presets.size()-8));else if(scrollbar.equals("preview"))previewLaneOffset=(int)Math.round(Math.clamp((y-221)/268,0,1)*Math.max(0,preview.slots-4));else laneOffset=(int)Math.round(Math.clamp((y-185)/390,0,1)*Math.max(0,draft.slots-4));}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(resizing&&!dragging.isBlank())return true;int step=dy>0?-1:dy<0?1:0;if(modal==1){browserOffset=Math.clamp(browserOffset+step,0,Math.max(0,(filtered().size()+2)/3-4));return true;}if(modal>0)return true;if(tab==2&&!editingPreset){if(px(x)>498&&preview!=null)previewLaneOffset=Math.clamp(previewLaneOffset+step,0,Math.max(0,preview.slots-4));else presetOffset=Math.clamp(presetOffset+step,0,Math.max(0,view.presets.size()-8));return true;}if((tab==0||editingPreset)&&draft.slots>4){laneOffset=Math.clamp(laneOffset+step,0,draft.slots-4);return true;}return false;}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(key==256){if(!dragging.isBlank()){dragging="";dragPreview=null;moved=false;modal=0;init();return true;}if(waiting)return true;if(modal>0){modal=0;init();return true;}if(editingPreset){restoreCalendar();tab=2;init();return true;}if(dirty){modal=6;init();return true;}}return super.keyPressed(key,scan,modifiers);}
    @Override public void onClose(){if(editingPreset){restoreCalendar();tab=2;init();}else if(dirty){modal=6;init();}else super.onClose();}
}
