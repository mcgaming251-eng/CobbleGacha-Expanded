package com.cobbleserverutils.machine;
import java.util.*;

/** Read-only Monte Carlo simulation. Own RNG/counters; never touches a player's saved state. */
public final class PullSimulation {
    public static final class Choice {
        public String id="",label="";public boolean pokemon,featured;public int min=1,max=1;public double weight=1,shiny;
    }
    public static final class Model {
        public String banner="";public boolean[] enabled={true,true,true,true,true};public double[] weights={72.3,20,5,1.8,.9};
        public int[] limits={50,180,350},counters={0,0,0};public boolean guaranteed,multiRare=true,fiftyExcludesItems=true;public int fiftyTier=-1;
        public boolean customPools;
        public List<List<Choice>> pools=new ArrayList<>(List.of(new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),new ArrayList<>()));
        public List<String> warnings=new ArrayList<>();
    }
    public static final class Row {public String id,label,tier;public boolean pokemon;public long pulls,quantity,shiny;public double percent;}
    public static final class Report {
        public String banner="",message="",seed="";public int requested,completed,batch;public boolean valid;
        public long[] tiers=new long[5],pity=new long[3];public int[] endingPity=new int[3];
        public long pokemon,items,shiny,featured,wins,losses,guaranteedFeatured;
        public List<Row> rows=new ArrayList<>();public List<String> warnings=new ArrayList<>();
    }
    private PullSimulation(){}
    public static Report run(Model m,int count,int batch,long seed){
        if(count<1||count>100_000||!Set.of(1,5,10).contains(batch))throw new IllegalArgumentException("Choose 1-100,000 pulls and a batch size of 1, 5 or 10");
        var report=new Report();report.banner=m.banner;report.requested=count;report.batch=batch;report.seed=Long.toString(seed);report.warnings.addAll(m.warnings);
        var weights=BannerTierRules.percentages(m.weights,m.enabled);
        for(int t=0;t<5;t++)if(m.enabled[t]&&(m.pools.get(t).isEmpty()||m.pools.get(t).stream().noneMatch(c->c.weight>0)))report.warnings.add("Enabled "+BannerTierRules.TIERS[t]+" pool has no usable rewards");
        if(!report.warnings.isEmpty()){report.warnings=report.warnings.stream().limit(64).map(s->s.length()>240?s.substring(0,240):s).toList();report.message="Repair the listed pools before testing or publishing.";return report;}
        Random rng=new Random(seed);int[] counters=m.counters.clone();boolean guaranteed=m.guaranteed;var rows=new LinkedHashMap<String,Row>();
        var pools=m.pools.stream().map(Pool::new).toList();var featuredPools=m.pools.stream().map(p->p.stream().filter(c->c.pokemon&&c.featured).toList()).toList();var otherPools=m.pools.stream().map(p->p.stream().filter(c->c.pokemon&&!c.featured).toList()).toList();
        Pool fiftyPool = null;
        if (m.fiftyTier >= 0 && !m.fiftyExcludesItems && !featuredPools.get(m.fiftyTier).isEmpty()) {
            var choices = m.pools.get(m.fiftyTier);
            if (m.customPools) {
                var branches = new ArrayList<>(choices.stream().filter(c -> !c.pokemon).toList());
                var pokemon = new Choice();
                pokemon.pokemon = true;
                pokemon.weight = choices.size() - branches.size();
                branches.add(pokemon);
                fiftyPool = new Pool(branches);
            } else {
                fiftyPool = pools.get(m.fiftyTier);
            }
        }
        for(int start=0;start<count;start+=batch){int n=Math.min(batch,count-start);int[] tiers=new int[n];
            for(int i=0;i<n;i++){int[] before=counters.clone(),roll=BannerTierRules.roll(counters,m.limits,rng.nextDouble()*100,weights,m.enabled);tiers[i]=roll[0];counters=new int[]{roll[1],roll[2],roll[3]};if(roll[0]>=2&&before[roll[0]-2]+1>=m.limits[roll[0]-2])report.pity[roll[0]-2]++;}
            if(n>=2&&m.multiRare&&m.enabled[1]&&Arrays.stream(tiers).allMatch(t->t==0))tiers[n-1]=1;
            for(int tier:tiers){Choice choice;
                var featured=featuredPools.get(tier);var others=otherPools.get(tier);
                Choice branch=tier==m.fiftyTier&&fiftyPool!=null?fiftyPool.draw(rng):null;
                if(tier==m.fiftyTier&&!featured.isEmpty()&&(branch==null||branch.pokemon)){
                    boolean forced=guaranteed||others.isEmpty();boolean win=forced||rng.nextBoolean();var group=win?featured:others;choice=group.get(rng.nextInt(group.size()));
                    if(forced)report.guaranteedFeatured++;else if(win)report.wins++;else report.losses++;guaranteed=!win;
                }else choice=branch==null?pools.get(tier).draw(rng):branch;
                report.tiers[tier]++;report.completed++;if(choice.pokemon)report.pokemon++;else report.items++;if(choice.featured)report.featured++;
                long quantity=choice.min+rng.nextInt(choice.max-choice.min+1);boolean shiny=choice.pokemon&&rng.nextDouble()*100<choice.shiny;if(shiny)report.shiny++;
                String key=tier+"/"+choice.id;var row=rows.get(key);if(row==null){row=new Row();row.id=choice.id;row.label=choice.label;row.tier=BannerTierRules.TIERS[tier];row.pokemon=choice.pokemon;rows.put(key,row);}row.pulls++;row.quantity+=quantity;if(shiny)row.shiny++;
            }
        }
        report.endingPity=counters;for(var row:rows.values())row.percent=row.pulls*100.0/report.completed;report.rows=rows.values().stream().sorted(Comparator.comparingLong((Row r)->r.pulls).reversed()).limit(200).toList();report.valid=true;report.message="Simulation only. No rewards given, wishes spent, or player progress changed.";return report;
    }
    private static final class Pool {
        final List<Choice> values;final double[] cumulative;final double total;
        Pool(List<Choice> values){this.values=values;cumulative=new double[values.size()];double sum=0;for(int i=0;i<values.size();i++)cumulative[i]=sum+=Math.max(0,values.get(i).weight);total=sum;}
        Choice draw(Random rng){double roll=rng.nextDouble()*total;int lo=0,hi=cumulative.length-1;while(lo<hi){int mid=(lo+hi)>>>1;if(cumulative[mid]>roll)hi=mid;else lo=mid+1;}return values.get(lo);}
    }
}
