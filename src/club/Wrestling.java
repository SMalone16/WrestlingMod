package club;

import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import net.kyori.adventure.text.Component;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class Wrestling extends JavaPlugin implements Listener {
    static final String CHANNEL="club:wrestle";
    static final class State {
        int mask, last, cooldown;
        double yaw;
        Pose pose;
        Match match;
    }
    static final class Match {
        final Player[] pair;
        final Bout bout=new Bout();
        final Mat mat;
        final Location[] home;
        int apart, start;
        boolean whistle;
        Match(Player a,Player b,Mat mat){
            pair=new Player[]{a,b};
            home=new Location[]{a.getLocation(),b.getLocation()};
            this.mat=mat;
        }
    }
    final Map<Player,State> states=new LinkedHashMap<>();
    final Set<Match> active=new LinkedHashSet<>();
    int clock;
    String leaders="";
    String id(Player p){ return "players."+p.getUniqueId()+"."; }
    boolean out(Player p){ return getConfig().getBoolean(id(p)+"out"); }

    @Override public void onEnable(){
        Bukkit.getPluginManager().registerEvents(this,this);
        var messenger=Bukkit.getMessenger();
        messenger.registerOutgoingPluginChannel(this,CHANNEL);
        messenger.registerIncomingPluginChannel(this,CHANNEL,(channel,p,data)->{
            State s=states.get(p);
            if(s==null || data.length!=2 || data[0]<0 || data[0]>7)return;
            s.mask=(data[0]<<8)|(data[1]&255);
            s.last=clock;
        });
        Bukkit.getOnlinePlayers().forEach(this::enter);
        standings();
        Bukkit.getScheduler().runTaskTimer(this,this::step,1,1);
    }
    void enter(Player p){
        State s=new State();
        s.yaw=Math.toRadians(p.getYaw());
        s.cooldown=clock+50;
        states.put(p,s);
        p.setGameMode(out(p)?GameMode.SPECTATOR:GameMode.ADVENTURE);
        p.setCollidable(false);
        p.setCanPickupItems(false);
        p.setFoodLevel(20);
        p.sendMessage("§6Wrestling §f• Click a nearby rival to start. YUI shoulders / GHJKL hips / NM, knees. /wrestle for leaders.");
    }
    @EventHandler public void join(PlayerJoinEvent e){ enter(e.getPlayer()); }
    @EventHandler public void quit(PlayerQuitEvent e){
        Player p=e.getPlayer();
        State s=states.get(p);
        if(s!=null && s.match!=null && !Bukkit.isStopping()){
            Match m=s.match;
            m.bout.end(m.pair[0]==p?1:0,"Forfeit");
            finish(m);
        }
        if(!Bukkit.isStopping())states.remove(p);
    }
    @EventHandler public void damage(EntityDamageEvent e){
        if(e.getEntity() instanceof Player || e instanceof EntityDamageByEntityEvent hit && hit.getDamager() instanceof Player)e.setCancelled(true);
    }
    @EventHandler public void use(PlayerInteractEvent e){ e.setCancelled(true); }
    @EventHandler public void interact(PlayerInteractEntityEvent e){
        e.setCancelled(true);
        if(e.getRightClicked() instanceof Player q)engage(e.getPlayer(),q);
    }
    @EventHandler public void attack(PrePlayerAttackEntityEvent e){
        e.setCancelled(true);
        if(e.getAttacked() instanceof Player q)engage(e.getPlayer(),q);
    }
    @EventHandler public void waitForWhistle(PlayerMoveEvent e){
        State s=states.get(e.getPlayer());
        if(s!=null && s.match!=null && clock<s.match.start && !(e instanceof PlayerTeleportEvent))
            e.setTo(s.match.mat.mark(s.match.pair[0]==e.getPlayer()?0:1));
    }
    @EventHandler public void pickup(EntityPickupItemEvent e){ if(e.getEntity() instanceof Player)e.setCancelled(true); }
    @EventHandler public void drop(PlayerDropItemEvent e){ e.setCancelled(true); }
    @EventHandler public void hunger(FoodLevelChangeEvent e){ e.setCancelled(true); }
    @EventHandler public void target(EntityTargetLivingEntityEvent e){ if(e.getTarget() instanceof Player)e.setCancelled(true); }

    boolean ready(Player p){
        State s=states.get(p);
        return s!=null && s.match==null && s.cooldown<=clock && p.getGameMode()==GameMode.ADVENTURE && !p.isInsideVehicle() && !p.isDead();
    }
    void engage(Player p,Player q){
        if(p==q || !ready(p) || !ready(q) || p.getWorld()!=q.getWorld() || !p.hasLineOfSight(q))return;
        // Paper validates the interaction packet. Also enforce reach to the nearest hitbox point.
        var box=q.getBoundingBox();
        var eye=p.getEyeLocation().toVector();
        var nearest=Vector.getMaximum(box.getMin(),Vector.getMinimum(box.getMax(),eye));
        if(eye.distanceSquared(nearest)>9)return;
        Location mid=p.getLocation().add(q.getLocation()).multiply(.5);
        for(Match other:active){
            Location c=other.mat.center;
            if(c.getWorld()==p.getWorld() && Math.abs(c.getBlockX()-mid.getBlockX())<=12
                && Math.abs(c.getBlockZ()-mid.getBlockZ())<=12){
                p.sendMessage("§eMove away from the other mat first.");
                return;
            }
        }
        Mat mat=Mat.create(p,q);
        if(mat==null){
            p.sendMessage("§eFind a clear 13 × 13 area away from other players.");
            return;
        }
        Match m=new Match(p,q,mat);
        active.add(m);
        for(Player who:m.pair)states.get(who).match=m;
        center(m,60);
    }
    void center(Match m,int delay){
        m.start=clock+delay;
        m.apart=0;
        for(int i=0;i<2;i++){
            Player p=m.pair[i];
            Location loc=m.mat.mark(i);
            State st=states.get(p);
            st.yaw=Math.toRadians(loc.getYaw());
            st.mask=0;
            p.setVelocity(new Vector());
            if(!p.teleport(loc)){ release(m); return; }
            pose(p,Bout.Position.STANCE);
        }
    }
    String countdown(Match m){
        return (m.bout.exits[0]+m.bout.exits[1]==0?"Wrestling Match Beginning in ":"Restart in ")+((m.start-clock+19)/20);
    }
    Bout.Frame frame(Player p,Vector axis){
        var input=p.getCurrentInput();
        double f=(input.isForward()?1:0)-(input.isBackward()?1:0);
        double r=(input.isRight()?1:0)-(input.isLeft()?1:0);
        State st=states.get(p);
        double yaw=Math.atan2(-axis.getX(),axis.getZ());
        double change=st.pose==null?0:Math.sin(yaw-st.yaw);
        st.yaw=yaw;
        // WASD is always relative to the contact line, even while looking at the sky.
        return new Bout.Frame(st.mask,0,f,r,change);
    }
    void pose(Player p,Bout.Position position){
        State st=states.get(p);
        Pose target=position.horizontal()?Pose.SWIMMING:Pose.SNEAKING;
        if(st.pose!=target){
            p.setPose(target,true);
            st.pose=target;
        }
    }
    void unlock(Player p){
        State s=states.get(p);
        if(s!=null && s.pose!=null){
            p.setPose(Pose.STANDING,false);
            s.pose=null;
        }
    }
    @Override public void onDisable(){
        for(Match m:List.copyOf(active))release(m);
        states.keySet().forEach(this::unlock);
    }
    // Snapshots include both bodies so bystanders see the same turn as the two wrestlers.
    String snapshot(){
        StringJoiner all=new StringJoiner(",","[","]");
        for(Match m:active){
            Bout b=m.bout;
            for(int i=0;i<2;i++){
                Player p=m.pair[i];
                int yaw=(int)Math.round(Math.toDegrees(Math.PI-states.get(p).yaw));
                all.add("["+p.getEntityId()+",\""+b.position(i)+"\","+yaw+","+(int)b.roll+","
                    +(int)(100*b.body[i].reach)+","+(int)(100*b.progress())+","+b.direction+"]");
            }
        }
        return all.toString();
    }
    void move(Player p,Vector axis,Bout b,int i,double distance,Bout.Frame input){
        pose(p,b.position(i));
        Bout.Body mine=b.body[i], other=b.body[1-i];
        double target=b.top<0?1.34:Math.abs(b.roll)>=55?1.12:1.24;
        double spring=(distance-target)*.29;
        double push=(mine.force-other.force)*.052+input.forward()*.085;
        double turn=(mine.twist+other.twist)*.038+input.strafe()*.10;
        Vector v=axis.clone().multiply(Bout.clip(spring+push,.33));
        v.add(new Vector(-axis.getZ(),0,axis.getX()).multiply(turn));
        v.setY(p.getVelocity().getY());
        p.setVelocity(v);
        if(clock%5==0){
            Location com=p.getLocation().add(axis.clone().multiply(mine.lean*.32))
                .add(-axis.getZ()*mine.side*.32,(b.top<0?1.1:b.top==i?.88:.45)+mine.level*.23,axis.getX()*mine.side*.32);
            p.getWorld().spawnParticle(Particle.DUST,com,2,.04,.04,.04,0,
                new Particle.DustOptions(mine.balance<.45?Color.RED:Color.AQUA,1.25f));
        }
    }
    void simulate(Match m){
        Player a=m.pair[0], b=m.pair[1];
        Bout bout=m.bout;
        if(a.getWorld()!=m.mat.center.getWorld() || b.getWorld()!=m.mat.center.getWorld()){ release(m); return; }
        if(clock<m.start)return;
        if(clock==m.start)m.whistle=true;
        boolean firstOut=m.mat.outside(a),secondOut=m.mat.outside(b);
        if(firstOut || secondOut){
            if(firstOut && secondOut){
                for(Player p:m.pair)p.sendMessage("§eBoth out together • neutral restart");
                bout.control(-1);
                bout.animation=0;
                bout.action=Bout.Action.NONE;
            }else{
                int i=firstOut?0:1;
                bout.exit(i);
                if(bout.winner>=0){ finish(m); return; }
                for(Player p:m.pair)p.sendMessage("§e"+m.pair[i].getName()+" out • "+m.pair[1-i].getName()+" +"+bout.exits[i]+" stalling");
            }
            center(m,20);
            return;
        }
        Vector delta=b.getLocation().subtract(a.getLocation()).toVector();
        if(delta.lengthSquared()>16 || Math.abs(delta.getY())>1.65 || !a.hasLineOfSight(b)){
            if(++m.apart>=12){
                if(bout.top>=0)bout.score(1-bout.top,1,"Escape");
                if(bout.points[0]!=bout.points[1]){
                    bout.end(bout.points[0]>bout.points[1]?0:1,"Separation decision");
                    finish(m);
                }else release(m);
            }
            return;
        }
        m.apart=0;
        double len=delta.setY(0).length();
        Vector axis=len<.001?new Vector(1,0,0):delta.multiply(1/len);
        Vector reverse=axis.clone().multiply(-1);
        Bout.Frame first=frame(a,axis), second=frame(b,reverse);
        bout.tick(first,second);
        if(bout.winner>=0){ finish(m); return; }
        move(a,axis,bout,0,len,first);
        move(b,reverse,bout,1,len,second);
        if(bout.calledAt==bout.ticks)for(Player p:m.pair){
            p.playSound(p.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,.8f,1.25f);
            p.sendMessage("§e"+bout.call+" §f• "+a.getName()+" "+bout.points[0]+" – "+bout.points[1]+" "+b.getName());
        }
    }
    void release(Match m){
        active.remove(m);
        m.mat.clear();
        for(int i=0;i<2;i++){
            Player p=m.pair[i];
            if(p.isOnline() && p.getWorld()==m.mat.center.getWorld()){
                p.setVelocity(new Vector());
                p.teleport(m.home[i]);
            }
            State s=states.get(p);
            unlock(p);
            s.match=null; s.mask=0; s.cooldown=clock+80;
        }
    }
    void finish(Match m){
        Bout b=m.bout;
        Player win=m.pair[b.winner], lose=m.pair[1-b.winner];
        boolean pin=b.finish.equals("Pin");
        release(m);
        for(int i=0;i<2;i++){
            Player p=m.pair[i];
            String key=id(p), stat=key+(p==win?"wins":"losses");
            getConfig().set(key+"name",p.getName());
            getConfig().set(stat,getConfig().getInt(stat)+1);
            getConfig().set(key+"points",getConfig().getInt(key+"points")+b.points[i]);
        }
        if(pin){
            getConfig().set(id(lose)+"out",true);
            lose.setGameMode(GameMode.SPECTATOR);
        }
        saveConfig();
        standings();
        Bukkit.broadcast(Component.text(b.finish+" • "+win.getName()+" over "+lose.getName()+" "+b.points[b.winner]+"–"+b.points[1-b.winner]+(pin?" • ELIMINATED: "+lose.getName():"")));
    }
    void standings(){
        var cfg=getConfig().getConfigurationSection("players");
        if(cfg==null){ leaders="First win takes the board"; return; }
        List<String> ids=new ArrayList<>(cfg.getKeys(false));
        ids.sort(Comparator.<String>comparingInt(k->cfg.getInt(k+".points")).reversed());
        leaders="PTS  "+String.join("   ",ids.stream().limit(3).map(k->cfg.getString(k+".name")+" "+cfg.getInt(k+".points")).toList());
        ids.sort(Comparator.<String>comparingInt(k->cfg.getInt(k+".wins")).reversed().thenComparingInt(k->cfg.getInt(k+".losses")));
        leaders+="\nW-L  "+String.join("   ",ids.stream().limit(3).map(k->cfg.getString(k+".name")+" "+cfg.getInt(k+".wins")+"-"+cfg.getInt(k+".losses")).toList());
    }
    String hud(Player p,State s){
        if(out(p))return "OUT  /  Spectating until round reset";
        if(s.match==null)return s.cooldown>clock?"Resetting stance…":"Click a rival to wrestle\nY U I   shoulders     G H J K L   hips     N M ,   knees";
        Match m=s.match;
        Bout b=m.bout;
        int i=m.pair[0]==p?0:1;
        if(clock<m.start)return countdown(m)+"\n"+(m.bout.exits[0]+m.bout.exits[1]==0?"Stay inside the black circle":b.call);
        Bout.Body me=b.body[i];
        String role=b.top<0?"NEUTRAL":b.top==i?"TOP":"BOTTOM";
        return (clock-m.start<12?"GO! ":"")+role+" • "+b.position(i)+"   "+b.points[i]+" : "+b.points[1-i]+"   "+m.pair[1-i].getName()+"   "+(b.ticks>=2400?"OT":(2400-b.ticks+19)/20+"s")+"   Exits "+b.exits[i]+"–"+b.exits[1-i]
            +"\nBase "+(int)(me.balance*100)+"%   Gas "+(int)(me.energy*100)+"%   "
            +(b.top<0?"Control "+(int)((i==0?1:-1)*b.edge*100/24)+"%":
                "Turn "+(int)b.roll+"   NF "+Math.min(4,b.near/20)+"   PIN "+b.flat+"/40")
            +"\n"+(b.flat>0?(b.top==i?"Hold center • keep pressure":"M + S • bridge against pressure"):b.ticks-b.calledAt<28?b.call:b.top<0?"A/D + wide high tie to throw":b.top==i?"Turn wide → settle center":"Post low or rotate out");
    }
    void step(){
        clock++;
        for(State s:states.values())if(clock-s.last>9)s.mask=0;
        for(Match m:List.copyOf(active))simulate(m);
        if(clock%2!=0)return;
        String poses=snapshot();
        states.forEach((p,s)->{
            String message=hud(p,s)+"\n\n"+leaders;
            if(s.match!=null && clock>=s.match.start){
                Bout b=s.match.bout;
                Bout.Body me=b.body[s.match.pair[0]==p?0:1];
                message+="\t"+(int)(100*me.side/me.base)+" "+(int)(100*me.lean/me.base)+" "+b.flat;
            }
            if(s.match==null || clock<s.match.start)message+="\t";
            message+="\t"+poses;
            if(s.match!=null && s.match.whistle)message+="\twhistle";
            p.sendPluginMessage(this,CHANNEL,message.getBytes(StandardCharsets.UTF_8));
        });
        for(Match m:active)m.whistle=false;
    }
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(args.length==1 && args[0].equalsIgnoreCase("reset") && sender.hasPermission("wrestling.reset")){
            for(Match m:List.copyOf(active))release(m);
            var cfg=getConfig().getConfigurationSection("players");
            if(cfg!=null)for(String k:cfg.getKeys(false))cfg.set(k+".out",null);
            saveConfig();
            for(Player p:Bukkit.getOnlinePlayers()){
                p.teleport(p.getWorld().getSpawnLocation());
                enter(p);
            }
            Bukkit.broadcast(Component.text("New wrestling round • records retained"));
        } else sender.sendMessage(leaders);
        return true;
    }
}
