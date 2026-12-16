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
        double lean, side, vx, vz, level, reach, energy=1, force, twist, base=1, balance=1;
        void load(Frame f) {
            int count=Integer.bitCount(f.keys);
            double x=0,y=0;
            for(int k=0;k<11;k++) if((f.keys & (1<<k))!=0){ x+=X[k]; y+=Y[k]; }
            double n=Math.max(1,count);
            reach+=(x/n-reach)*.24;
            level+=(y/n-level)*.21;
            int held=count+(f.forward!=0?1:0)+(f.strafe!=0?1:0);
            double effort=count==0?(held==0?0:.36):1/Math.sqrt(n);
            double recovery=.014/(1+2*held);
            double cost=held==0?0:.004+.002*held+.002*effort;
            energy=Math.max(0,Math.min(1,energy+recovery-cost));
            double aligned=Math.max(0,Math.cos(f.facing));
            double drive=clip(f.forward,1), circle=clip(f.strafe,1);
            double power=effort*(.36+.64*energy)*(.18+.82*aligned)*(.42+.58*balance);
            base=1-.28*level-.16*Math.abs(reach)+.17*Math.max(0,-drive);
            force=power*(count==0?drive:drive<0?-.5:1+.46*drive-.18*Math.abs(reach));
            // Off-axis contact supplies a moment arm. Circling into the reach adds rotation.
            twist=power*((count==0?0:reach)+.48*circle+.22*clip(f.yawRate/.13,1)+.32*Math.sin(f.facing));
        }
        // Local axes point in opposite directions for the two wrestlers.
        double netRight,netForward,driftRight,driftForward;
        void integrate(Body other) {
            netRight=twist-other.twist;
            netForward=force-other.force;
            driftRight=.58*driftRight+.42*clip(.072*netRight,.13);
            driftForward=.58*driftForward+.42*clip(.068*netForward,.13);
            double height=1+.31*level;
            vx=.78*vx+.036*(force*.55-other.force*height-lean*base);
            vz=.79*vz+.038*(twist*.35-other.twist*height-side*base);
            lean=clip(lean+vx,1.6);
            side=clip(side+vz,1.6);
            balance=Math.max(0,1-radius());
        }
        double radius(){return Math.hypot(lean,side)/(1.32*base);}
        // Sustained leverage shifts weight even once the spring response stabilizes.
        // Preserve the simulated direction and let a real shove break balance early.
        boolean displaced(double load,Body attacker){
            if(load>radius()){
                double x=side, y=lean;
                if(Math.hypot(x,y)<.01){x=-attacker.twist;y=-attacker.force;}
                if(Math.hypot(x,y)<.01)y=-1;
                double scale=load*1.32*base/Math.hypot(x,y);
                side=x*scale;lean=y*scale;
            }
            balance=Math.max(0,1-radius());
            return radius()>=1-1e-8;
        }
        String vector(int precision){
            return q(side/(1.32*base),precision)+" "+q(lean/(1.32*base),precision)+" "+
                q(twist,precision)+" "+q(force,precision);
        }
        static long q(double v,int precision){return Math.round(v*precision);}
    }
    // Height in blocks above the mat, estimated from the same pose centers as the rig.
    double centerHeight(int i){
        double h=switch(position(i)){
            case STANCE,TIE -> .82;
            case SHOT,SPRAWL,BASE,BRIDGE -> .55;
            case BELLY,BACK,FLAT -> .35;
            case SIDE -> .50;
            case COVER -> .93;
            case AIR -> .9+1.03*Math.sin(Math.PI*progress())-.50*progress();
            case LIFT -> .85+.21*Math.sin(Math.PI*progress());
            case LAND,ROLLED -> .83-.48*progress();
            case RISE -> .55+.27*progress();
            default -> .72;
        };
        return Math.max(.22,h+.09*body[i].level-.075*(1-body[i].balance));
    }
    int contact,broken=-1,brokenTicks,flattened;
    boolean connected(){return phase!=Phase.NEUTRAL || animation>0 || contact>0;}
    String metrics(int i,int rival){
        return body[i].vector(1000)+" "+body[1-i].vector(6)+" "+
            Math.round(body[i].energy*100)+" "+flat+" "+(connected()?rival:-1)+" "+
            (brokenTicks>0?(broken==i?1:2):0)+" "+
            Math.round(100*centerHeight(i))+" "+Math.round(6*centerHeight(1-i))+" "+
            Math.round(100*body[i].driftRight)+" "+Math.round(100*body[i].driftForward)+" "+
            Math.round(10*spin)+" "+(top<0?0:i==top?1:2)+" "+Math.round(roll);
    }
    boolean breaksBase(int attacker,double load){
        if(!body[1-attacker].displaced(load,body[attacker]))return false;
        broken=1-attacker;brokenTicks=6;
        return true;
    }
    final Body[] body={new Body(),new Body()};
    final int[] points=new int[2], exits=new int[2];
    int top=-1, winner=-1, ticks, near, flat, recovery, quiet;
    double edge, roll, spin, rebound;
    String call="Neutral", finish="";
    int calledAt=-100;
    enum Phase { NEUTRAL, SCRAMBLE, RIDE, PIN }
    Phase phase=Phase.NEUTRAL;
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
    enum Move { REST, TIE, THROW, FAKE, SHOT, SPRAWL, BRACE, CIRCLE, POST, RIDE, TURN,
        ANKLE, PEEL, BASE, STAND, SWITCH, CLEAR, CAPTURE, ROLL, COVER, BRIDGE }
    static final int HIGH=7, MID=248, LOW=1792;
    static final int CENTER=(1<<1)|(1<<5)|(1<<9);
    final Move[] moves={Move.REST,Move.REST};
    final double[] setup={0,0}, attempts={0,0};
    final Move[] previous={Move.REST,Move.REST};
    Action action=Action.NONE;
    int animation,duration,actor,direction=1;
    int priorTop=-1, initiator, scrambleAge, grace;
    double momentum, standProgress;
    boolean thrown, nearPaid;
    static boolean has(Frame f,int mask){return (f.keys & mask)!=0;}
    static boolean wide(Frame f,int row){return has(f,row & ~CENTER);}
    static boolean forward(Frame f){return f.forward>.5;}
    static boolean back(Frame f){return f.forward<-.5;}
    static boolean lateral(Frame f){return Math.abs(f.strafe)>.5;}
    static double side(Frame f){
        double sum=0;
        for(int k=0;k<11;k++)if((f.keys & (1<<k))!=0)sum+=X[k];
        return sum;
    }
    static int sign(double d){return d<0?-1:1;}
    static boolean sameSide(Frame f){return lateral(f) && side(f)*f.strafe>0;}
    static double gas(Body b){return .70+.30*b.energy;}
    void say(String s){call=s;calledAt=ticks;}
    void transition(Action next,int i,int length,double sign){
        actor=i;direction=sign(sign);action=next;duration=animation=length;
    }
    double progress(){return animation==0?0:1-(double)animation/duration;}
    String role(int i){
        return switch(phase){
            case NEUTRAL -> "NEUTRAL";
            case SCRAMBLE -> "SCRAMBLE / FUNK";
            case RIDE -> top==i?"REFEREE'S TOP":"REFEREE'S BOTTOM";
            case PIN -> top==i?"PINNING • TOP":"PINNING • DEFEND";
        };
    }
    String controls(int i){
        return switch(phase){
            case NEUTRAL -> "YUI tie | A/D + GHJKL throw | W + NM, shoot | NM, fake | D + NM, sprawl";
            case SCRAMBLE -> "YUI post | A/D + hips roll | W + NM, capture | S + NM, clear";
            case RIDE -> top==i?"W + Y/I half nelson | A/D + hips tilt | U/J ride | NM, ankle ride":
                "YUI peel | W + J stand | A/D + hips switch | NM, base/clear";
            case PIN -> top==i?"U/J/M + W cover | Y/I or wide hips turn | NM, anchor":
                "M + S bridge | A/D + N/, or hips roll | YUI frame";
        };
    }
    Move decode(int i,Frame f){
        if(f.keys==0)return Move.REST;
        boolean hi=has(f,HIGH),mid=has(f,MID),low=has(f,LOW);
        return switch(phase){
            case NEUTRAL -> {
                if(low && back(f))yield Move.BRACE;
                if(low && f.strafe>.5 && !forward(f))yield Move.SPRAWL;
                if(low && forward(f))yield Move.SHOT;
                if(mid && back(f))yield Move.BRACE;
                if(mid && sameSide(f))yield Move.THROW;
                if(low)yield Move.FAKE;
                if(hi)yield Move.TIE;
                yield Move.CIRCLE;
            }
            case SCRAMBLE -> {
                if(low && back(f))yield Move.CLEAR;
                if(mid && lateral(f))yield Move.ROLL;
                if(low && forward(f))yield Move.CAPTURE;
                if(hi)yield Move.POST;
                if(low)yield Move.BASE;
                yield Move.CIRCLE;
            }
            case RIDE -> {
                if(i==top){
                    if(wide(f,HIGH) || mid && sameSide(f))yield Move.TURN;
                    if(low)yield Move.ANKLE;
                    yield Move.RIDE;
                }
                if(mid && lateral(f) && wide(f,MID))yield Move.SWITCH;
                if(mid && has(f,1<<5) && forward(f))yield Move.STAND;
                if(low && lateral(f))yield Move.CLEAR;
                if(low)yield Move.BASE;
                if(hi)yield Move.PEEL;
                yield Move.BASE;
            }
            case PIN -> {
                if(i==top){
                    if(wide(f,HIGH) || mid && sameSide(f))yield Move.TURN;
                    if(has(f,CENTER) && !wide(f,HIGH|MID|LOW))yield Move.COVER;
                    if(low)yield Move.ANKLE;
                    yield Move.RIDE;
                }
                if(lateral(f) && (low || mid))yield Move.ROLL;
                // A held leg post must not become a bridge on exposure.
                if(low && back(f))yield Move.BRIDGE;
                if(hi)yield Move.POST;
                yield Move.BASE;
            }
        };
    }
    Position position(int i){
        boolean mover=i==actor;
        if(animation>0)return switch(action){
            case THROW -> mover?Position.LIFT:Position.AIR;
            case FINISH -> mover?Position.DRIVE:Position.LAND;
            case SWITCH -> mover?Position.SWITCH:Position.ROLLED;
            case STAND -> mover?Position.RISE:Position.RELEASE;
            default -> Position.STANCE;
        };
        Move m=moves[i];
        return switch(phase){
            case NEUTRAL -> switch(m){
                case TIE -> Position.TIE;
                case THROW -> Position.LOAD;
                case SHOT,FAKE -> Position.SHOT;
                case SPRAWL,BRACE -> Position.SPRAWL;
                default -> Position.STANCE;
            };
            case SCRAMBLE -> switch(m){
                case ROLL -> Position.ROLLED;
                case CAPTURE -> Position.DRIVE;
                case CLEAR,POST,BASE -> Position.BASE;
                default -> Position.BELLY;
            };
            case RIDE -> i!=top && flattened>0?Position.BELLY:i==top?(m==Move.TURN?Position.TURN:Position.RIDE):
                (m==Move.STAND?Position.RISE:m==Move.SWITCH?Position.SWITCH:
                    m==Move.REST?Position.BELLY:Position.BASE);
            case PIN -> i==top?Position.COVER:
                flat>0?Position.FLAT:m==Move.BRIDGE?Position.BRIDGE:
                Math.abs(roll)>=75?Position.BACK:Position.SIDE;
        };
    }
    static boolean outside(int x,int z){return Math.hypot(x,z)>5.5;}
    static boolean ring(int x,int z){return !outside(x,z)&&Math.hypot(x,z)>=4.5;}
    void exit(int i){
        if(winner>=0)return;
        if(++exits[i]>=3){end(1-i,"Forfeit • three exits");return;}
        settleNear();
        score(1-i,exits[i],"Stalling");
        control(-1);
        for(int j=0;j<2;j++){
            double energy=body[j].energy;
            body[j]=new Body();body[j].energy=energy;
        }
        decide();
    }
    void score(int i,int amount,String name){points[i]+=amount;say(name+" +"+amount);}
    void clearAttempts(){
        for(int i=0;i<2;i++){attempts[i]=0;previous[i]=Move.REST;}
        recovery=0;rebound=0;edge=0;standProgress=0;
    }
    void control(int i){
        contact=flattened=0;
        for(Body b:body){b.driftRight=b.driftForward=b.netRight=b.netForward=b.lean=b.side=b.vx=b.vz=0;b.balance=1;}
        top=i;phase=i<0?Phase.NEUTRAL:Phase.RIDE;
        priorTop=-1;roll=spin=edge=rebound=0;
        near=flat=recovery=quiet=0;nearPaid=false;
        setup[0]=setup[1]=0;clearAttempts();
        action=Action.NONE;animation=0;grace=4;
        moves[0]=moves[1]=Move.REST;
    }
    void end(int i,String reason){winner=i;finish=reason;}
    void settleNear(){
        if(top>=0 && near>=40 && !nearPaid){score(top,Math.min(4,near/20),"Near fall");nearPaid=true;}
        near=flat=0;
    }
    void startScramble(int i,boolean launch,int dir,int oldTop,double seed){
        priorTop=oldTop;initiator=i;thrown=launch;direction=dir;
        top=-1;phase=Phase.SCRAMBLE;scrambleAge=0;
        momentum=(i==0?1:-1)*seed;edge=momentum;
        roll=spin=0;clearAttempts();edge=momentum;grace=0;
        if(launch)transition(Action.THROW,i,14,dir);
        else {action=Action.NONE;animation=0;}
        say(launch?"Throw in motion • roll through or secure control":"Scramble • secure control or clear");
    }
    void resolveScramble(int i,boolean clear){
        int old=priorTop;boolean launch=thrown;int dir=direction;
        if(clear){
            if(old>=0)score(1-old,1,"Escape");else say("Back to neutral");
            int bottom=old>=0?1-old:initiator;
            control(-1);
            transition(Action.STAND,bottom,8,dir);
            return;
        }
        if(old<0)score(i,3,launch&&i==initiator?"Throw":"Takedown");
        else if(i!=old)score(i,2,"Reversal");
        else say("Ride recovered");
        boolean expose=launch&&i==initiator;
        control(i);
        if(expose){phase=Phase.PIN;roll=dir*65;near=0;}
        transition(old>=0&&i!=old?Action.SWITCH:Action.FINISH,i,6,dir);
    }
    public void tick(Frame a,Frame b){
        if(winner>=0)return;
        ticks++;
        if(brokenTicks>0)brokenTicks--;
        if(contact>0)contact--;
        if(flattened>0)flattened--;
        Frame[] f={a,b};
        for(int i=0;i<2;i++)body[i].load(f[i]);

        if(animation>0 && --animation==0)action=Action.NONE;
        for(int i=0;i<2;i++)moves[i]=decode(i,f[i]);
        if(top>=0 && animation==0 && moves[top]==Move.TURN){
            // Redirect part of a forward drive across the opponent at the selected shoulder.
            Body aBody=body[top];
            double across=(forward(f[top])?.72:.16)*Math.max(0,aBody.force)*Math.abs(clip(side(f[top]),1));
            aBody.twist+=sign(side(f[top]))*across;
            aBody.force-=across*.48;
        }
        for(int i=0;i<2;i++)body[i].integrate(body[1-i]);
        if(phase==Phase.NEUTRAL && animation==0){
            for(Move m:moves)if(m==Move.TIE || m==Move.THROW || m==Move.SHOT)contact=8;
        }
        if(grace>0)grace--;
        else if(animation==0 || phase==Phase.SCRAMBLE){
            switch(phase){
                case NEUTRAL -> neutral(f);
                case SCRAMBLE -> scramble(f);
                case RIDE -> ride(f);
                case PIN -> pin(f);
            }
        }
        if(winner>=0)return;
        if(ticks==2400 && phase==Phase.PIN)settleNear();
        decide();
    }
    void decide(){
        int lead=points[0]-points[1];
        if(Math.abs(lead)>=15 && phase!=Phase.PIN)end(lead>0?0:1,"Technical fall");
        else if(ticks>=2400 && lead!=0)end(lead>0?0:1,ticks==2400?"Decision":"Sudden victory");
    }
    void neutral(Frame[] f){
        double[] power=new double[2];
        for(int i=0;i<2;i++){
            Move m=moves[i],opp=moves[1-i];
            Body me=body[i],other=body[1-i];
            setup[i]=Math.max(0,Math.min(1,setup[i]+(m==Move.TIE?.035:m==Move.FAKE?.022:-.012)));
            if(m==Move.THROW){
                power[i]=(1.05+.45*setup[i]+.25*(1-other.balance))*gas(me);
                if(opp==Move.BRACE || opp==Move.SPRAWL)power[i]=0;
                if(lateral(f[1-i]) && f[i].strafe*f[1-i].strafe<0)power[i]*=.70;
            }else if(m==Move.SHOT){
                power[i]=(1.45+.30*setup[i])*gas(me);
                if(opp==Move.SPRAWL || opp==Move.BRACE)power[i]=0;
            }else if(m==Move.SPRAWL && opp==Move.SHOT)power[i]=1.8*gas(me);
            if(m!=previous[i])attempts[i]=0;
            previous[i]=m;
        }
        for(int i=0;i<2;i++){
            attempts[i]=Math.max(0,attempts[i]+(power[i]>0?power[i]-power[1-i]*.75:-2));
        }
        edge=clip((attempts[0]-attempts[1])*1.5,24);
        for(int i=0;i<2;i++)if(power[i]>power[1-i] && attempts[i]>attempts[1-i]+4
            && breaksBase(i,(attempts[i]-attempts[1-i])/15)){
            Move m=moves[i];
            startScramble(i,m==Move.THROW,sign(lateral(f[i])?f[i].strafe:side(f[i])),-1,12);
            return;
        }
    }
    double scramblePower(int i,Frame f){
        Move m=moves[i],opp=moves[1-i];
        double p=switch(m){
            case CAPTURE -> 1.45;
            case ROLL -> 1.35;
            case POST -> .80;
            case CLEAR -> .95;
            case BASE -> .45;
            default -> 0;
        };
        if(m==Move.CAPTURE && opp==Move.CLEAR)p*=.35;
        if(m==Move.ROLL && opp==Move.POST)p*=.55;
        if(thrown && i!=initiator && m==Move.ROLL && f.strafe*direction<0)p+=1.05;
        return p*gas(body[i]);
    }
    void scramble(Frame[] f){
        scrambleAge++;
        double diff=scramblePower(0,f[0])-scramblePower(1,f[1]);
        momentum=clip(momentum*.985+diff,40);edge=clip(momentum,24);
        // Clearing is a route out, not a takedown. A roll can reverse the lead.
        int clearing=moves[0]==Move.CLEAR?0:moves[1]==Move.CLEAR?1:-1;
        if(clearing>=0 && (priorTop<0 || clearing!=priorTop)
            && moves[1-clearing]!=Move.CAPTURE && scrambleAge>=12){
            recovery++;
            if(recovery>=10 && animation==0){resolveScramble(clearing,true);return;}
        }else recovery=Math.max(0,recovery-2);
        int leader=momentum>0?0:1;
        if(animation==0 && scrambleAge>=14 && Math.abs(momentum)>8 && (Math.abs(momentum)>=24 || diff*momentum>0)
            && breaksBase(leader,Math.abs(momentum)/24)){
            resolveScramble(momentum>0?0:1,false);return;
        }
        if(scrambleAge>=80){
            if(priorTop>=0)resolveScramble(priorTop,false);
            else {control(-1);say("No control • neutral");}
        }
    }
    void ride(Frame[] f){
        int bottom=1-top;
        Move t=moves[top],d=moves[bottom];
        double pressure=switch(t){case RIDE -> 1.15;case ANKLE -> 1.0;case TURN -> .65;default -> .15;};
        pressure*=gas(body[top]);
        if(forward(f[top]) && (t==Move.RIDE || t==Move.ANKLE))pressure+=.65*gas(body[top]);
        if(t==Move.TURN){
            Body attacker=body[top], defender=body[bottom];
            // Signed moment about the defender's long axis: height * lateral
            // force plus an off-center downward load. Units are game units.
            double arm=clip(side(f[top]),1);
            double height=has(f[top],HIGH)?.42:.24;
            double down=.48*Math.max(0,attacker.netForward);
            double moment=height*attacker.netRight+.38*arm*down;
            boolean posting=d==Move.BASE || d==Move.PEEL || d==Move.CLEAR;
            double resistance=(posting?.48:.07)*(.15+.85*defender.energy)*defender.base;
            double torque=Math.copySign(Math.max(0,Math.abs(moment)-resistance),moment);
            double inertia=.85+.35*defender.balance+.25*defender.energy;
            spin=clip(.68*spin+2.55*torque/inertia,5);
            roll=clip(roll+spin,100);
        }else {spin*=.45;roll*=.91;}
        // A sliding base alone cannot expose the back without enough rotation.
        if(t==Move.TURN && Math.abs(roll)>=55 && breaksBase(top,Math.abs(roll)/55)){
            spin=0;
            phase=Phase.PIN;near=flat=0;nearPaid=false;clearAttempts();grace=2;
            say("Back exposed • cover or bridge");return;
        }
        if((t==Move.RIDE || t==Move.ANKLE) && pressure>1 && flattened==0
            && d!=Move.BASE && d!=Move.PEEL && breaksBase(top,0)){
            flattened=10;
            standProgress=rebound=setup[bottom]=0;
            say("Base broken • rebuild with legs");
        }
        if(flattened>0){
            if(d==Move.BASE || d==Move.PEEL)flattened--;
            return;
        }
        double stand=d==Move.STAND?Math.max(0,1.65*gas(body[bottom])-pressure):0;
        double turn=d==Move.SWITCH?Math.max(0,1.75*gas(body[bottom])-pressure):0;
        // Establish a base/peel first for an easier stand; ankle rides counter leg clears.
        if(d==Move.PEEL || d==Move.BASE || d==Move.CLEAR)
            setup[bottom]=Math.min(1,setup[bottom]+(t==Move.ANKLE&&d==Move.CLEAR?.008:.04));
        else if(d!=Move.STAND && d!=Move.SWITCH)setup[bottom]*=.97;
        if(d==Move.STAND){
            standProgress=Math.max(0,standProgress+(stand>0?stand*(1+setup[bottom]):-1));
            rebound=0;
            if(stand>0 && breaksBase(bottom,standProgress/22)){score(bottom,1,"Escape");control(-1);transition(Action.STAND,bottom,8,1);}
        }else if(d==Move.SWITCH){
            rebound=Math.max(0,rebound+(turn>0?turn*(1+setup[bottom]):-1));standProgress=0;
            if(turn>0 && breaksBase(bottom,rebound/14))startScramble(bottom,false,sign(f[bottom].strafe),top,8);
        }else{standProgress=Math.max(0,standProgress-2);rebound=Math.max(0,rebound-1);}
    }
    void pin(Frame[] f){
        int bottom=1-top;
        Move t=moves[top],d=moves[bottom];
        double cover=(t==Move.COVER?(forward(f[top])?2.65:2.05):t==Move.TURN?1.25:t==Move.ANKLE?.8:.15)*gas(body[top]);
        double escape=(switch(d){case BRIDGE -> 2.4;case ROLL -> 2.65;case POST -> 1.45;case BASE -> .8;default -> .25;})*gas(body[bottom]);
        if(d==Move.ROLL && f[bottom].strafe*roll<0)escape+=.55;
        double delta=cover-escape;
        double previousRoll=roll;
        roll=sign(roll)*Math.max(0,Math.min(100,Math.abs(roll)+delta*1.8));
        if(delta>0 && t==Move.COVER && Math.abs(roll)<88 && breaksBase(top,Math.min(1,Math.abs(roll)/88)))
            roll=sign(roll)*Math.max(88,Math.abs(roll));
        if(Math.abs(roll)<55 || delta<0 && breaksBase(bottom,0)){
            boolean earned=near>=40 && !nearPaid;
            settleNear();spin=0;phase=Phase.RIDE;clearAttempts();nearPaid=false;grace=4;
            roll=sign(roll)*Math.min(54,Math.abs(roll));
            if(!earned)say("Back clear • referee's position");return;
        }
        spin=roll-previousRoll;
        near++;
        flat=Math.abs(roll)>=88 && t==Move.COVER && delta>.35?flat+1:0;
        if(flat>=40)end(top,"Pin");
    }
    // The game adapter calls this for a physical break in contact.
    void separate(){
        if(winner>=0)return;
        settleNear();
        int controller=phase==Phase.SCRAMBLE?priorTop:top;
        if(controller>=0)score(1-controller,1,"Escape");
        control(-1);decide();
    }
}
