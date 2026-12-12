package com.cobbleserverutils.machine.client;
import com.cobbleserverutils.machine.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;
public final class EventScreen extends AdminScreenBase {
    private EventManager.View view=new EventManager.View();private String selected="",id="",name="",delay="0",duration="60",confirm="";private List<String> categories=new ArrayList<>(List.of("banners"));private EditBox idField,nameField,delayField,durationField;private int offset,previewOffset;private boolean controls;
    public EventScreen(Screen parent){super("EVENT MANAGER",parent);}
    public static void open(){var mc=Minecraft.getInstance();var screen=new EventScreen(mc.screen);mc.setScreen(screen);screen.request("EVENT_LIST",false);}
    public void update(MachineWire.View response){waiting=false;message=response.message;confirm="";if(response.events!=null){view=response.events;if(!view.message.isEmpty())message=view.message;if(!view.selected.isEmpty())select(view.selected,false);}init();}
    private EventManager.Summary selected(){return view.events.stream().filter(e->e.id.equals(selected)).findFirst().orElse(null);}
    private void select(String value,boolean refresh){selected=value;var e=selected();if(e!=null){id=e.id;name=e.name;duration=""+e.durationMs/60_000;delay=""+Math.max(0,(e.startsAt-view.serverTime)/60_000);categories=new ArrayList<>(e.categories);}previewOffset=0;confirm="";if(refresh)request("EVENT_PREVIEW",false);}
    private void capture(){if(idField!=null){id=idField.getValue().trim();name=nameField.getValue().trim();delay=delayField.getValue().trim();duration=durationField.getValue().trim();}}
    protected void layout(){
        idField=nameField=delayField=durationField=null;
        button(812,20,120,"Back",this::onClose);button(26,81,118,"New event","Create a saved event from the server's current settings. Prepare the settings you want first, then save a snapshot.",()->{selected="";id="";name="";delay="0";duration="60";controls=false;categories=new ArrayList<>(List.of("banners"));view.preview=List.of();init();});button(152,81,118,"Refresh",()->request("EVENT_LIST",false));
        offset=Math.clamp(offset,0,Math.max(0,view.events.size()-7));for(int i=offset;i<Math.min(view.events.size(),offset+7);i++){var e=view.events.get(i);button(26,131+(i-offset)*39,244,(e.id.equals(selected)?"> ":"")+e.name,"Select this saved event to inspect its settings or manage when it runs. Status: "+e.status+".",()->{capture();select(e.id,true);});}
        button(26,425,116,"Previous",()->{capture();offset=Math.max(0,offset-7);init();});button(151,425,119,"Next",()->{capture();offset+=7;init();});
        button(300,81,304,controls?"Event setup":"> Event setup","Name the event, choose which settings to include and save a snapshot of the server's current configuration.",()->{capture();controls=false;confirm="";init();});
        button(616,81,306,controls?"> Start / stop":"Start / stop","Schedule or start a saved event. When it finishes, restore the settings from before the event.",()->{capture();controls=true;confirm="";init();});
        if(!controls){
            idField=field(314,141,228,id,48,"Event ID","A unique internal name using lowercase letters, digits, underscores or hyphens. Example: winter_festival. Use the same ID to update an existing snapshot.");
            nameField=field(559,141,349,name,80,"Event name","The friendly name displayed in the event list. Example: Winter Festival.");
            delayField=field(314,192,228,delay,12,"Start in (minutes)","A delay from the time you click Schedule. Enter 1 or more to schedule a future start, such as 60 for one hour. To start immediately, use Start now instead.");
            durationField=field(559,192,349,duration,12,"Run for (minutes)","How long the event stays active. Enter 60 for one hour or 1440 for one day. The server restores the previous settings when the time ends.");
            int i=0;for(String category:List.of("banners","quests","shop","templates")){String c=category;String label=switch(c){case "templates"->"Machine templates";case "shop"->"Shop settings";case "banners"->"Banners";default->"Quest settings";};button(314+(i%2)*300,252+(i/2)*31,289,(categories.contains(c)?"Included: ":"Excluded: ")+label,"Include or exclude "+label.toLowerCase(Locale.ROOT)+" in this event's snapshot. Player balances, quest progress, machine stock and collected payments are never captured.",()->{capture();if(categories.contains(c))categories.remove(c);else categories.add(c);init();});i++;}
            eventButton(314,334,289,"Save current settings","EVENT_CAPTURE","Save the server's CURRENT settings for the included sections as this event's snapshot. Replaces the saved snapshot for this ID. Does not start the event.");
            eventButton(619,334,289,"Save name and timing","EVENT_SAVE","Update the name and start/duration settings of the selected saved event. Keeps its captured configuration unchanged.");
        }else{
            eventButton(314,164,289,"Schedule start","EVENT_SCHEDULE","Schedule the saved event using Start in and Run for from Event setup. Applies the captured settings at that time and restores the previous settings when it ends.");
            eventButton(619,164,289,"Start now","EVENT_START","Immediately apply this event's saved settings for its configured duration. Previous settings are saved for restoration.");
            eventButton(314,203,289,"Cancel scheduled start","EVENT_CANCEL","Cancel this event's future start time. This does not stop an already active event.");
            eventButton(619,203,289,"Delete saved event","EVENT_DELETE","Delete this saved event and its snapshot. You cannot delete an active event.");
            eventButton(314,267,289,"End and restore settings","EVENT_FINISH","End the active event and restore its previous settings. If an administrator edited those settings during the event, newer edits are protected and restoration may need review.");
            eventButton(619,267,289,"Resolve: keep newer edits","EVENT_KEEP","Finish restoration while keeping settings changed since the event began. Use this when restoration reports a conflict. The original snapshot remains in event history.");
        }
        button(300,498,196,"View saved contents","Inspect which sections and files were captured in the selected event. Does not change the running server.",()->request("EVENT_PREVIEW",false));
    }
    private void eventButton(int x,int y,int w,String label,String action,String hint){button(x,y,w,confirm.equals(action)?"Confirm: "+label:label,hint+" Click twice to confirm.",()->request(action,true));}
    private String actionName(String action){return switch(action){case "EVENT_CAPTURE"->"save the current server settings";case "EVENT_SAVE"->"save the event name and timing";case "EVENT_START"->"start this event now";case "EVENT_SCHEDULE"->"schedule this event";case "EVENT_CANCEL"->"cancel its scheduled start";case "EVENT_DELETE"->"delete this saved event";case "EVENT_KEEP"->"finish restoration and keep newer edits";default->"end the active event and restore previous settings";};}
    private void request(String action,boolean review){
        capture();if(Set.of("EVENT_CAPTURE","EVENT_SAVE","EVENT_SCHEDULE","EVENT_START").contains(action)){
            if(!id.matches("[a-z0-9_-]{1,48}")||name.isBlank()){message="In Event setup, enter a name and an ID using lowercase letters, digits, _ or -.";return;}
            try{long start=Long.parseLong(delay),minutes=Long.parseLong(duration);if(start<0||minutes<1||minutes>527040)throw new NumberFormatException();if(action.equals("EVENT_SCHEDULE")&&start<1){message="Set Start in to at least 1 minute in Event setup, or choose Start now.";return;}}catch(NumberFormatException e){message="Use whole minutes: Start in must be 0 or more; Run for must be 1 to 527040.";return;}
            if(categories.isEmpty()){message="Include at least one settings section in Event setup.";return;}
        }
        if(review&&!confirm.equals(action)){confirm=action;message="Ready to "+actionName(action)+". Click the highlighted Confirm button again to apply.";init();return;}confirm="";
        try{var r=new MachineWire.Request();r.action=action.equals("EVENT_KEEP")?"EVENT_FINISH":action;r.id=selected;r.group=action.equals("EVENT_KEEP");var e=selected();r.value=r.action.equals("EVENT_FINISH")?view.runtimeRevision:e==null?"":e.revision;
            if(Set.of("EVENT_CAPTURE","EVENT_SAVE","EVENT_SCHEDULE","EVENT_START").contains(action)){r.event=new EventStore.Draft();r.event.id=id;r.event.name=name;r.event.expected=e==null?"":e.revision;r.event.categories=new ArrayList<>(categories);r.event.startsAt=Long.parseLong(delay)==0?0:Math.addExact(System.currentTimeMillis(),Math.multiplyExact(Long.parseLong(delay),60_000));r.event.durationMs=Math.multiplyExact(Long.parseLong(duration),60_000);}
            waiting=true;sent=System.currentTimeMillis();MachineScreen.sender.accept(r);
        }catch(Exception ex){waiting=false;message="Enter an event ID, name and valid times in minutes.";}
    }
    protected void draw(GuiGraphics g){
        text(g,"SAVED EVENTS",26,116,0xffeddaa3,244);if(view.events.isEmpty()){text(g,"No saved events yet.",26,145,0xffa4c1d1,244);text(g,"Choose New event to begin.",26,164,0xffa4c1d1,244);}
        if(!controls){card(g,300,119,622,250," ");text(g,"Event ID",314,125,0xffa4c1d1,228);text(g,"Event name",559,125,0xffa4c1d1,349);text(g,"Start in (minutes)",314,176,0xffa4c1d1,228);text(g,"Run for (minutes)",559,176,0xffa4c1d1,349);text(g,"Settings to include in the snapshot",314,230,0xffeddaa3,580);}
        else{card(g,300,119,622,250,"RUN A SAVED EVENT");text(g,selected.isBlank()?"Choose a saved event from the list first.":"Selected: "+name,314,143,0xffa4c1d1,590);text(g,"End the active event",314,245,0xffeddaa3,590);text(g,"Restore protects settings edited while the event was running.",314,311,0xffa4c1d1,590);var e=selected();if(e!=null)text(g,"Status: "+e.status+" - "+e.message,314,340,0xffa4c1d1,590);}
        text(g,view.active.isBlank()?"Server status: no active event":"Server status: "+view.active+" - "+view.phase,300,382,0xff8fe0c7,622);
        int y=405;for(int i=previewOffset;i<Math.min(view.preview.size(),previewOffset+3);i++){text(g,view.preview.get(i),300,y,0xffa4c1d1,620);y+=17;}
        if(view.preview.isEmpty())text(g,"Save a snapshot, then use Start / stop to run it.",300,405,0xffa4c1d1,622);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(x/scale>290){previewOffset=Math.clamp(previewOffset-(int)Math.signum(dy),0,Math.max(0,view.preview.size()-3));return true;}offset=Math.clamp(offset-(int)Math.signum(dy),0,Math.max(0,view.events.size()-7));capture();init();return true;}
}
