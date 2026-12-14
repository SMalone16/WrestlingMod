package club;

/** One fixed 50 ms step per Paper tick. All angles in radians except roll. */
public final class Bout {
    public record Frame(int keys, double facing, double forward, double strafe, double yawRate) {}
    public static final String KEYS = "yuighjklnm,";
    static final double[] X = {-.65,0,.65,-1,-.5,0,.5,1,-.65,0,.65};
    static final int[] Y = {1,1,1,0,0,0,0,0,-1,-1,-1};
    static double clip(double x,double limit) { return Math.max(-limit,Math.min(limit,x)); }

    public static final class Body {
        // Center of mass displaced from the feet along and across the line of contact.
        double lean, side, vx, vz, level, reach, energy=1, force, twist, base, balance=1;
        void load(Frame f) {
            int count=Integer.bitCount(f.keys);
            double x=0,y=0;
            for(int k=0;k<11;k++) if((f.keys & (1<<k))!=0){ x+=X[k]; y+=Y[k]; }
            double n=Math.max(1,count);
            reach+=(x/n-reach)*.24;
            level+=(y/n-level)*.21;
            double effort=count==0?0:1/Math.sqrt(n);
            energy=Math.max(0,Math.min(1,energy+(count==0?.011:-.0028*n)));
            double aligned=Math.max(0,Math.cos(f.facing));
            double drive=clip(f.forward,1), circle=clip(f.strafe,1);
            double power=effort*(.36+.64*energy)*(.18+.82*aligned)*(.42+.58*balance);
            base=1-.28*level-.16*Math.abs(reach)+.17*Math.max(0,-drive);
            force=power*(1+.46*drive-.18*Math.abs(reach));
            // Off-axis contact supplies a moment arm. Circling into the reach adds rotation.
            twist=power*(reach+.48*circle+.22*clip(f.yawRate/.13,1)+.32*Math.sin(f.facing));
        }
        void integrate(Body other,Frame f) {
            double height=1+.31*level;
            vx=.78*vx+.036*(force*.55+f.forward*.27-other.force*height-lean*base);
            vz=.79*vz+.038*(twist*.35+other.twist*height+.19*f.strafe-side*base);
            lean=clip(lean+vx,1.6);
            side=clip(side+vz,1.6);
            balance=Math.max(0,1-Math.hypot(lean,side)/(1.32*base));
        }
        double attack(Body other) {
            double leverage=1+.26*(other.level-level)+.34*(1-other.balance);
            return force*leverage+.56*Math.abs(twist);
        }
    }
    final Body[] body={new Body(),new Body()};
    final int[] points=new int[2];
    int top=-1, winner=-1, ticks, near, flat, recovery, quiet;
    double edge, roll, spin, rebound;
    String call="Neutral", finish="";
    int calledAt;
    boolean nearPaid;

    void score(int i,int amount,String name) {
        points[i]+=amount;
        call=name+" +"+amount;
        calledAt=ticks;
    }
    void control(int i) {
        top=i;
        roll=spin=edge=rebound=0;
        near=flat=recovery=quiet=0;
        nearPaid=false;
    }
    void end(int i,String reason) { winner=i; finish=reason; }

    public void tick(Frame a,Frame b) {
        if(winner>=0)return;
        ticks++;
        body[0].load(a); body[1].load(b);
        body[0].integrate(body[1],a); body[1].integrate(body[0],b);
        if(top<0) {
            edge=clip(edge*.975+body[0].attack(body[1])-body[1].attack(body[0]),40);
            if(Math.abs(edge)>=24) {
                int i=edge>0?0:1;
                score(i,3,"Takedown");
                control(i);
            }
        } else {
            ride(top==0?b:a);
        }
        if(winner>=0)return;
        if(ticks==2400 && near>=40 && !nearPaid){
            score(top,Math.min(4,near/20),"Near fall");
            nearPaid=true;
        }
        int lead=points[0]-points[1];
        if(Math.abs(lead)>=15 && near==0) end(lead>0?0:1,"Technical fall");
        else if(ticks>=2400 && lead!=0) end(lead>0?0:1,ticks==2400?"Decision":"Sudden victory");
    }
    void ride(Frame bottomFrame) {
        int bottom=1-top;
        Body t=body[top], d=body[bottom];
        // Opponents face each other. Matching local sides counters the turn.
        double turn=t.twist*(1+.44*t.level);
        double counter=d.twist*(1+.44*Math.abs(d.level));
        double torque=turn-clip(counter,Math.abs(turn)+Math.abs(roll)*.008);
        double cover=t.force*(1-.74*Math.abs(t.reach))*(1-.32*t.level);
        double post=d.force*(1-.38*d.level);
        double restoring=.004+.012*post+Math.max(0,.45-t.force)*.03;
        spin=.81*spin+torque*.96-roll*restoring;
        roll=clip(roll+spin,100);
        if(Math.abs(roll)>=100)spin=0;
        // A turn exposes the back. Centered pressure must then settle both shoulders.
        if(Math.abs(roll)>=55 && cover>.52 && cover>post+.15) {
            roll=Math.copySign(Math.min(100,Math.abs(roll)+3.5*cover),roll);
            spin*=.45;
        }
        if(Math.abs(roll)>=55){
            near++;
            flat=Math.abs(roll)>=88 && cover>.53 && cover>post+.15 && Math.abs(t.reach)<.37 ? flat+1:0;
            if(flat>=40){ end(top,"Pin"); return; }
        } else {
            flat=0;
            if(near>0) {
                if(near>=40 && !nearPaid){
                    score(top,Math.min(4,near/20),"Near fall");
                    nearPaid=true;
                }
                near=0;
                quiet=12;
            }
            if(quiet>0)quiet--;
            if(Math.abs(roll)<25 && quiet==0)nearPaid=false;
        }
        // Build a base for space or commit to a rotating switch underneath.
        if(Math.abs(roll)<43 && quiet==0){
            recovery=Math.max(0,recovery+(Math.abs(d.reach)<.45 && post+.38*Math.max(0,-bottomFrame.forward)>cover+.32?1:-2));
            rebound=Math.max(0,rebound*.975+Math.abs(d.twist)*(1-.55*d.level)-cover*.82-.16);
            if(rebound>12){ score(bottom,2,"Reversal"); control(bottom); }
            else if(recovery>=27){ score(bottom,1,"Escape"); control(-1); }
        } else { recovery=0; rebound=0; }
    }
}
