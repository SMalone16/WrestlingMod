package club;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

// Build only in clear air, leaving the terrain and anything built on it untouched.
final class Mat {
    final Location center;
    final Map<Block,Material> tiles=new HashMap<>();
    Mat(Location center){ this.center=center; }

    static Mat create(Player a,Player b){
        Location mid=a.getLocation().add(b.getLocation()).multiply(.5);
        World w=a.getWorld();
        int base=Math.max(a.getLocation().getBlockY(),b.getLocation().getBlockY());
        levels: for(int y=base;y<=base+4 && y+2<w.getMaxHeight();y++){
            Mat mat=new Mat(new Location(w,mid.getBlockX()+.5,y+1,mid.getBlockZ()+.5));
            for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
                Location floor=mat.center.clone().add(x,-1,z);
                if(!w.getWorldBorder().isInside(floor))return null;
                Block block=floor.getBlock();
                for(int dy=0;dy<=2;dy++)
                    if(block.getRelative(0,dy,0).getType()!=Material.AIR)continue levels;
                mat.tiles.put(block,Bout.ring(x,z)?Material.BLACK_WOOL:Material.ORANGE_WOOL);
            }
            for(Player p:w.getPlayers()){
                if(p==a || p==b || p.getGameMode()==GameMode.SPECTATOR)continue;
                Location loc=p.getLocation().subtract(mat.center);
                if(Math.abs(loc.getX())<6.8 && Math.abs(loc.getZ())<6.8 && loc.getY()>-3 && loc.getY()<2)
                    return null;
            }
            mat.tiles.forEach((block,type)->block.setType(type,false));
            return mat;
        }
        return null;
    }
    void clear(){
        tiles.forEach((block,type)->{
            if(block.getType()==type)block.setType(Material.AIR,false);
        });
    }
    Location mark(int i){
        Location loc=center.clone().add(i==0?-.8:.8,0,0);
        loc.setYaw(i==0?-90:90);
        return loc;
    }
    boolean outside(Player p){
        Location loc=p.getLocation();
        return Bout.outside(loc.getBlockX()-center.getBlockX(),loc.getBlockZ()-center.getBlockZ());
    }
}
