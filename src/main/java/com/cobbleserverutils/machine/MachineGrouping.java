package com.cobbleserverutils.machine;
import java.util.*;
public final class MachineGrouping {
    public static List<MachineWire.Row> rows(List<MachineWire.Row> rows) {
        Map<String,List<MachineWire.Row>> grouped=new LinkedHashMap<>();
        for(var r:rows)grouped.computeIfAbsent(r.group.isBlank()?r.id:r.group,k->new ArrayList<>()).add(r);
        List<MachineWire.Row> result=new ArrayList<>();
        for(var group:grouped.values()) {
            var first=group.getFirst();var r=new MachineWire.Row();r.id=first.id;r.label=first.label;r.icon=first.icon;r.detail=group.size()>1?"Grouped exact Pokemon / individual stats vary":first.detail;r.pokemon=first.pokemon;r.group=first.group;r.quantity=first.quantity;
            for(var member:group)if(member.members.isEmpty())r.members.add(member.id);else r.members.addAll(member.members);
            if(group.size()>1)r.label=first.label+" ("+r.members.size()+")";
            r.count=group.stream().anyMatch(e->e.count<0)?-1:group.stream().mapToInt(e->e.count).sum();r.chance=group.stream().mapToDouble(e->e.chance).sum();
            for(String key:first.stats.keySet()) {
                var values=group.stream().filter(e->e.count!=0).map(e->e.stats.get(key)).filter(Objects::nonNull).toList();
                if(values.isEmpty())values=group.stream().map(e->e.stats.get(key)).filter(Objects::nonNull).toList();
                int min=values.stream().mapToInt(Integer::intValue).min().orElse(0),max=values.stream().mapToInt(Integer::intValue).max().orElse(0);
                r.ranges.put(key,min==max?""+min:min+"-"+max);
            }
            if(group.size()==1)r.stats=new LinkedHashMap<>(first.stats);
            result.add(r);
        }
        return result;
    }
}
