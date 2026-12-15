package com.cobbleserverutils.machine.client;

import java.util.*;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** Tooltips use the same logical canvas as their controls, including small GUI scales. */
final class MenuHelp {
    private record Tip(int x,int y,int w,int h,String title,String body){}
    private final List<Tip> tips=new ArrayList<>();
    void clear(){tips.clear();}
    void clearArea(int x,int y,int w,int h){tips.removeIf(t->t.x>=x&&t.y>=y&&t.x+t.w<=x+w&&t.y+t.h<=y+h);}
    void add(AbstractWidget widget,String title,String body){add(widget.getX()-4,widget.getY(),widget.getWidth()+8,widget.getHeight(),title,body);}
    void add(int x,int y,int w,int h,String title,String body){
        if(body==null||body.isBlank())return;
        tips.removeIf(t->t.x==x&&t.y==y&&t.w==w&&t.h==h);
        tips.add(new Tip(x,y,w,h,title,body));
    }
    void draw(GuiGraphics g,Font font,int mx,int my,int width,int height){
        for(int i=tips.size()-1;i>=0;i--){var t=tips.get(i);if(mx<t.x||mx>=t.x+t.w||my<t.y||my>=t.y+t.h)continue;
            int wrap=Math.min(276,width-38);var lines=font.split(Component.literal(t.body),wrap);int boxW=wrap+20,boxH=31+lines.size()*11;
            int x=Math.clamp(mx+12,10,Math.max(10,width-boxW-10)),y=my+16;
            if(y+boxH>height-10)y=Math.max(10,my-boxH-8);
            g.pose().pushPose();g.pose().translate(0,0,600);
            com.cobbleserverutils.client.NeonSkin.popup(g,x,y,boxW,boxH,com.cobbleserverutils.client.NeonSkin.Tone.ICE);
            g.drawString(font,font.plainSubstrByWidth(t.title,wrap),x+10,y+8,com.cobbleserverutils.client.NeonSkin.HEADING,false);
            int lineY=y+24;for(var line:lines){g.drawString(font,line,x+10,lineY,com.cobbleserverutils.client.NeonSkin.LABEL,false);lineY+=11;}
            g.flush();g.pose().popPose();return;
        }
    }
    static String describe(String label){
        String s=label.toLowerCase(Locale.ROOT);
        if(s.equals("back")||s.equals("close")||s.equals("cancel"))return "Return to the previous screen. Unsaved changes are not applied.";
        if(s.equals("refresh"))return "Reload the latest information from the server. Unsaved edits on this screen may be replaced.";
        if(s.equals("<")||s.equals("previous")||s.equals("up"))return "Show the previous page.";
        if(s.equals(">")||s.equals("next")||s.equals("down"))return "Show the next page.";
        if(s.contains("admin tools"))return "Open server administration tools. Each tool checks your permissions separately.";
        if(s.contains("machine directory")||s.equals("machines"))return "View known machines, their owners and coordinates. Administrators can pause individual machines or teleport to them.";
        if(s.equals("rewards")||s.equals("loot table"))return "Choose a reward to edit its weight, prize quantity or stock limit. The chance is calculated from all available reward weights.";
        if(s.equals("stock"))return "Manage resources stored in this machine. Player machines must be stocked before those rewards can be won.";
        if(s.equals("pokemon / pc"))return "Transfer Pokemon from your storage into this machine. Player machines give away the actual Pokemon you deposit.";
        if(s.equals("payment item")||s.equals("payment"))return "Choose the exact item and number of items charged for one play. Custom item components are preserved.";
        if(s.equals("earnings")||s.equals("payments"))return "View and withdraw items collected from players paying to use this machine. This is separate from prize stock.";
        if(s.equals("templates"))return "Save or load reusable machine settings. Templates do not copy stocked items, Pokemon, earnings or the service PIN.";
        if(s.contains("save")&&s.contains("template"))return "Save this machine's setup as a reusable template. Resource stock, earnings and PINs are excluded.";
        if(s.equals("make copy"))return "Create a copy of this machine's configuration. Player resources, Pokemon and collected payments are not duplicated.";
        if(s.contains("stock / restock"))return "Set how many prize bundles can be won, choose unlimited stock, or refill limited stock on a daily, weekly or monthly schedule.";
        if(s.startsWith("supply:"))return "Unlimited prizes never run out. Limited prizes use the bundle limit below and stop dropping when the available stock reaches zero.";
        if(s.startsWith("auto restock:"))return "Choose when limited prize stock refills to its saved limit. Daily resets at midnight UTC, weekly on Monday and monthly on the first day. None means manual refills only.";
        if(s.contains("restock saved"))return "Refill this reward to its already saved stock limit now. Save a changed limit first.";
        if(s.contains("save stock"))return "Apply the stock limit and refill schedule to this reward. Use Refill now to replenish it immediately.";
        if(s.contains("use held"))return "Copy the item in your main hand as the payment token, including its custom components. This sets the currency without taking the item.";
        if(s.contains("find item")||s.contains("browse items"))return "Search registered items by name or namespace:item_id. Custom items can also be copied from your hand with their components.";
        if(s.contains("typed id")||s.contains("item id / components"))return "Use a full item ID, optionally followed by data components. Copy a working item from your hand when it requires custom mod components.";
        if(s.contains("withdraw collected"))return "Move this machine's stored payment items into your inventory. Prize stock is unaffected.";
        if(s.contains("withdraw"))return "Return the selected stored resource to your inventory or Pokemon storage.";
        if(s.contains("set weight")||s.equals("weight"))return "Weight is relative, not a percentage. A reward with weight 2 is twice as likely as one with weight 1, while both have stock.";
        if(s.contains("prize quantity"))return "Set how many items are given when this reward wins. This is different from the number of prize bundles available in stock.";
        if(s.contains("remove row"))return "Remove the selected reward from the machine's prize list. Withdraw stored resources first if you want to recover them.";
        if(s.contains("group")||s.contains("individual"))return "Grouping combines matching Pokemon species and forms in the customer prize list. Different stats appear as ranges. Each original Pokemon keeps its own stats.";
        if(s.contains("transfer selected"))return "Move the selected resource into this machine. Quantity sets how many items to transfer; weight controls their relative chance of winning.";
        if(s.contains("custom pokemon")||s.equals("add pokemon"))return "Create a Pokemon reward with chosen species, form and stats. This is an administrator-only source of prizes.";
        if(s.startsWith("scope:"))return "Private templates belong to you. Shared templates can be reused by other authorized administrators.";
        if(s.contains("load selected"))return "Apply the selected template's settings to this machine. Templates do not supply prize resources.";
        if(s.contains("delete selected"))return "Remove the selected saved template. Machines already created from it keep their settings.";
        if(s.contains("user mode"))return "Player-owned machine. Choose a 4-8 digit service PIN, deposit your prizes and select what players pay. The PIN is required each time the service panel is reopened.";
        if(s.contains("admin mode"))return "Administrator-managed machine. Only authorized administrators can edit or break it. Prizes can be generated without depositing resources.";
        if(s.contains("gacha ui")||s.contains("wish menu"))return "Use this machine as a physical shortcut to Wish Collection. Players use the normal banners and their own wishes.";
        if(s.contains("pin")||s.contains("unlock"))return "Enter the owner's 4-8 digit service PIN to manage this machine. Closing the service panel locks it again.";
        if(s.contains("operator recovery"))return "Open the service panel using administrator permissions when the owner's PIN is unavailable.";
        if(s.startsWith("shiny:"))return "Choose whether the created Pokemon is shiny. This sets the actual prize Pokemon, rather than a shiny chance.";
        if(s.startsWith("gender:"))return "Cycle through valid gender preferences. The species must support the selected gender.";
        if(s.startsWith("form:"))return "Choose a form supported by the selected species and installed Pokemon packs.";
        if(s.startsWith("nature:"))return "Choose a fixed nature, or leave it random when the Pokemon is created.";
        if(s.startsWith("ability:"))return "Choose an ability supported by this Pokemon, or use its normal random selection.";
        if(s.contains("random iv")||s.contains("fixed iv"))return "Random lets Cobblemon generate this stat's IV. Fixed uses the entered value from 0 to 31.";
        if(s.contains("perfect iv"))return "Set all six IVs to 31. EVs are unchanged.";
        if(s.contains("clear ev"))return "Set all six EVs to zero. IVs are unchanged.";
        if(s.contains("preview pokemon"))return "Generate a preview of the chosen Pokemon settings. This does not add a reward or give a Pokemon to a player.";
        if(s.equals("details"))return "Choose the Pokemon's species, level, form, nature, ability and held item.";
        if(s.contains("ivs / evs"))return "Set individual values (IVs) and effort values (EVs). IVs range from 0 to 31. EVs allow 0-252 per stat and 510 total.";
        if(s.equals("search"))return "Filter the list using the text you entered. Names and item IDs can be searched.";
        if(s.equals("clear"))return "Clear the search and show the full list again.";
        if(s.equals("teleport"))return "Teleport to this machine's saved location and dimension. The server checks your teleport permission.";
        if(s.equals("enable")||s.equals("disable"))return "Allow or pause new plays on this machine without deleting its configuration or stored prizes.";
        if(s.contains("all machines"))return "Pause or enable new plays across this server. Existing machine settings and stored resources are retained.";
        return "";
    }
}
