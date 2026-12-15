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
    enum Action { NONE, THROW, FINISH, SWITCH, STAND }
    enum Position {
        STANCE, TIE, SHOT, SPRAWL, LOAD, LIFT, AIR, DRIVE, LAND,
        RIDE, BASE, BELLY, TURN, SIDE, BACK, BRIDGE, COVER, FLAT,
        SWITCH, ROLLED, RISE, RELEASE;
        boolean horizontal(){
            return switch(this){
                case SPRAWL, AIR, LAND, BELLY, SIDE, BACK, BRIDGE, COVER, FLAT, ROLLED -> true;
                default -> false;
            };
        }
    }
    Action action=Action.NONE;
    int animation, duration, actor, direction;
    double[] winding={0,0};

    void transition(Action next,int i,int length,double sign){
        actor=i;
        direction=sign<0?-1:1;
        action=next;
        duration=animation=length;
    }
    double progress(){ return animation==0?0:1-(double)animation/duration; }
    Position position(int i){
        boolean mover=i==actor;
        if(animation>0)return switch(action){
            case THROW -> mover?Position.LIFT:Position.AIR;
            case FINISH -> mover?Position.DRIVE:Position.LAND;
            case SWITCH -> mover?Position.SWITCH:Position.ROLLED;
            case STAND -> mover?Position.RISE:Position.RELEASE;
            default -> Position.STANCE;
        };
        Body me=body[i], other=body[1-i];
        if(top<0){
            if(Math.abs(winding[i])>2.5)return Position.LOAD;
            if(me.level<-.38)return Position.SHOT;
            if(other.level<-.45 && me.force>.24 && me.level>=0)return Position.SPRAWL;
            return me.force>.05?Position.TIE:Position.STANCE;
        }
        double tilt=Math.abs(roll);
        if(top==i)return tilt>=55?Position.COVER:Math.abs(me.twist)>.22?Position.TURN:Position.RIDE;
        if(flat>0)return Position.FLAT;
        if(tilt>=55 && me.force>.32)return Position.BRIDGE;
        if(tilt>=75)return Position.BACK;
        if(tilt>=22)return Position.SIDE;
        return recovery>0 || rebound>1 || me.force>.26?Position.BASE:Position.BELLY;
    }
    boolean nearPaid;

    final int[] exits=new int[2];
    // The outer edge of the painted tile is the scoring boundary.
    static boolean outside(int x,int z){ return Math.hypot(x,z)>5.5; }
    static boolean ring(int x,int z){ return !outside(x,z) && Math.hypot(x,z)>=4.5; }
    void exit(int i){
        if(winner>=0)return;
        if(++exits[i]>=3){
            end(1-i,"Forfeit • three exits");
            return;
        }
        score(1-i,exits[i],"Stalling");
        control(-1);
        action=Action.NONE;
        animation=0;
        for(int j=0;j<2;j++){
            double energy=body[j].energy;
            body[j]=new Body();
            body[j].energy=energy;
        }
        decide();
    }

    void score(int i,int amount,String name) {
        points[i]+=amount;
        call=name+" +"+amount;
        calledAt=ticks;
    }
    void control(int i) {
        top=i;
        roll=spin=edge=rebound=0;
        near=flat=recovery=quiet=0;
        winding[0]=winding[1]=0;
        nearPaid=false;
    }
    void end(int i,String reason) { winner=i; finish=reason; }

    public void tick(Frame a,Frame b) {
        if(winner>=0)return;
        ticks++;
        body[0].load(a); body[1].load(b);
        body[0].integrate(body[1],a); body[1].integrate(body[0],b);
        if(animation>0 && --animation==0)action=Action.NONE;
        if(action==Action.THROW){
            // During flight neither side can score back points. A low post reduces exposure on landing.
            if(animation==1){
                Body defender=body[1-top];
                roll=direction*(68-35*defender.force*Math.max(0,-defender.level));
            }
        } else if(top<0) {
            wind(0,a); wind(1,b);
            double torqueLead=(Math.abs(winding[0])*(1-body[1].balance)-Math.abs(winding[1])*(1-body[0].balance))*.35;
            edge=clip(edge*.975+torqueLead+body[0].attack(body[1])-body[1].attack(body[0]),40);
            if(Math.abs(edge)>=24) {
                int i=edge>0?0:1;
                boolean launch=Math.abs(winding[i])>4 && body[1-i].balance<.78;
                double sign=launch?winding[i]:body[i].twist;
                score(i,3,launch?"Throw":"Takedown");
                control(i);
                transition(launch?Action.THROW:Action.FINISH,i,launch?14:6,sign);
            }
        } else {
            ride(top==0?b:a);
        }
        if(winner>=0)return;
        if(ticks==2400 && near>=40 && !nearPaid){
            score(top,Math.min(4,near/20),"Near fall");
            nearPaid=true;
        }
        decide();
    }
    void decide(){
        int lead=points[0]-points[1];
        if(Math.abs(lead)>=15 && near==0) end(lead>0?0:1,"Technical fall");
        else if(ticks>=2400 && lead!=0) end(lead>0?0:1,ticks==2400?"Decision":"Sudden victory");
    }
    void wind(int i,Frame input){
        Body b=body[i];
        // Build signed angular impulse only by circling WITH an off-center upper tie.
        double arm=b.reach*input.strafe>0 && b.level>-.2 ? b.twist*(.8+.45*b.level) : 0;
        winding[i]=winding[i]*.89+arm;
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
            if(rebound>12){ score(bottom,2,"Reversal"); control(bottom); transition(Action.SWITCH,bottom,10,d.twist); }
            else if(recovery>=27){ score(bottom,1,"Escape"); control(-1); transition(Action.STAND,bottom,8,d.twist); }
        } else { recovery=0; rebound=0; }
    }
}
