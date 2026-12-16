package club;
import java.util.function.BooleanSupplier;

public class Check {
    static Bout.Frame f(String keys,int forward,int strafe){
        int mask=0;
        for(char c:keys.toCharArray()){
            int bit=Bout.KEYS.indexOf(c);
            if(bit<0)throw new IllegalArgumentException("Unknown key "+c);
            mask|=1<<bit;
        }
        return new Bout.Frame(mask,0,forward,strafe,0);
    }
    static final Bout.Frame REST=f("",0,0), SHOT=f("m",1,0), SPRAWL=f("m",0,1),
        LEFT=f("ghj",0,-1), RIGHT=f("kl",0,1), BRACE=f("m",-1,0),
        COVER=f("m",1,0), BRIDGE=f("m",-1,0), STAND=f("j",1,0), RIDE=f("j",1,0);
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void run(Bout b,Bout.Frame a,Bout.Frame d,int ticks){while(ticks-->0)b.tick(a,d);}
    static void until(Bout b,Bout.Frame a,Bout.Frame d,int ticks,BooleanSupplier done,String label){
        while(ticks-->0 && !done.getAsBoolean())b.tick(a,d);
        check(done.getAsBoolean(),label+" phase="+b.phase+" score="+b.points[0]+":"+b.points[1]+" edge="+b.edge);
    }
    public static void main(String[] args){
        check(Bout.ring(5,0)&&!Bout.outside(5,2)&&Bout.outside(5,3),"mat boundary");
        for(int direction:new int[]{-1,1}){
            Bout tiredBottom=new Bout(), posted=new Bout();
            tiredBottom.control(0);posted.control(0);
            tiredBottom.body[1].energy=0;
            Bout.Frame half=f(direction<0?"y":"i",1,0), post=f("m",0,0);
            run(tiredBottom,half,post,15);
            check(tiredBottom.body[0].driftRight*direction>0 &&
                tiredBottom.body[1].driftRight*direction<0,"both slide across in the same world direction");
            check(tiredBottom.spin*direction>0 && tiredBottom.roll*direction>0,"mirrored moment");
            run(tiredBottom,half,post,22);
            run(posted,half,post,37);
            check(tiredBottom.phase==Bout.Phase.PIN && tiredBottom.flat==0,"tired post turns without automatic pin");
            check(tiredBottom.moves[1]==Bout.Move.BASE,"held M stays a base after exposure");
            run(tiredBottom,half,post,45);
            check(tiredBottom.phase==Bout.Phase.PIN && tiredBottom.flat==0 && tiredBottom.winner<0,
                "a turn alone cannot start the fall count");
            tiredBottom.tick(half,BRIDGE);
            check(tiredBottom.moves[1]==Bout.Move.BRIDGE && tiredBottom.flat==0,"S + M initiates a bridge");
            check(posted.phase==Bout.Phase.RIDE && Math.abs(posted.roll)<10,"fresh post resists rotation");
            check(posted.metrics(0,2).split(" ").length==19,"sphere protocol");
        }
        Bout straight=new Bout();straight.control(1);
        run(straight,REST,RIDE,30);
        check(straight.roll==0 && straight.body[0].driftForward<0,"centered pressure slides without turning");
        Bout contact=new Bout();
        check(!contact.connected(),"neutral starts free");
        contact.tick(REST,f("u",0,0));
        check(contact.connected()&&contact.metrics(0,23).split(" ")[10].equals("23"),"tie engages both");
        run(contact,REST,REST,8);
        check(!contact.connected(),"release clears camera");
        contact.body[0].side=.414;
        check(contact.metrics(0,23).startsWith("314 "),"precise local displacement");
        check(contact.metrics(1,7).split(" ")[4].equals("2"),"coarse opponent displacement");
        Bout.Body rested=new Bout.Body(), tired=new Bout.Body();
        tired.energy=.1;
        rested.load(SHOT);tired.load(SHOT);
        check(rested.force>tired.force && rested.energy<1,"force scales with stamina");
        double low=tired.energy;
        tired.load(REST);check(tired.energy>low,"rest recovers");
        rested.energy=tired.energy=.5;
        rested.load(f("u",0,0));tired.load(LEFT);
        check(rested.energy>tired.energy,"fewer keys conserve energy");
        Bout balance=new Bout();
        balance.body[1].side=1.55;
        balance.attempts[0]=5;balance.previous[0]=Bout.Move.SHOT;
        balance.tick(SHOT,REST);
        check(balance.phase==Bout.Phase.SCRAMBLE && balance.broken==1,"off balance shot breaks base early");
        Bout ride=new Bout();ride.control(0);ride.grace=0;
        ride.body[1].side=1.55;
        ride.tick(RIDE,STAND);
        check(ride.position(1)==Bout.Position.BELLY && ride.flattened>0,"ride breaks weak base");
        Bout b=new Bout();
        run(b,f("u",0,0),REST,100);
        check(b.phase==Bout.Phase.NEUTRAL&&b.points[0]==0,"tie is setup only");
        run(b,f("m",0,0),REST,100);
        check(b.phase==Bout.Phase.NEUTRAL&&b.points[0]==0,"fake is setup only");
        run(b,LEFT,BRACE,100);
        check(b.phase==Bout.Phase.NEUTRAL,"hips back stops throw");
        final Bout sprawl=new Bout();
        until(sprawl,SHOT,SPRAWL,60,()->sprawl.phase==Bout.Phase.SCRAMBLE,"sprawl creates a counter opportunity");
        check(sprawl.initiator==1&&sprawl.points[0]==0,"sprawl prevents original shot score");
        until(sprawl,REST,SHOT,80,()->sprawl.top==1,"sprawl followed by capture");
        check(sprawl.points[1]==3,"counter takedown");
        final Bout shot=new Bout();
        until(shot,SHOT,REST,90,()->shot.top==0,"shot to control");
        check(shot.points[0]==3,"one takedown");
        run(shot,RIDE,REST,80);
        check(shot.points[0]==3&&shot.top==0,"no repeat takedown");
        final Bout launch=new Bout();
        until(launch,LEFT,REST,60,()->launch.phase==Bout.Phase.SCRAMBLE,"cowboy enters scramble");
        check(launch.action==Bout.Action.THROW&&launch.position(1)==Bout.Position.AIR,"throw pose");
        check(launch.points[0]==0,"no score before control");
        until(launch,LEFT,REST,80,()->launch.phase==Bout.Phase.PIN,"throw to exposure");
        check(launch.points[0]==3,"throw one takedown");
        final Bout counter=new Bout();
        until(counter,LEFT,REST,60,()->counter.phase==Bout.Phase.SCRAMBLE,"second throw");
        until(counter,LEFT,RIGHT,80,()->counter.top==1,"roll through with mirrored strafe");
        check(counter.points[0]==0&&counter.points[1]==3,"counter wins control");
        final Bout clear=new Bout();
        until(clear,SHOT,REST,60,()->clear.phase==Bout.Phase.SCRAMBLE,"shot scramble");
        until(clear,REST,BRACE,60,()->clear.phase==Bout.Phase.NEUTRAL,"scramble clear");
        check(clear.points[0]+clear.points[1]==0,"no control no score");
        final Bout escape=new Bout();escape.control(0);
        run(escape,RIDE,STAND,60);
        check(escape.top==0&&escape.points[1]==0,"ride pressure counters stand");
        until(escape,REST,STAND,80,()->escape.phase==Bout.Phase.NEUTRAL,"stand-up escape");
        check(escape.points[1]==1,"escape scores one");
        final Bout reversal=new Bout();reversal.control(0);
        until(reversal,REST,RIGHT,60,()->reversal.phase==Bout.Phase.SCRAMBLE,"switch enters scramble");
        until(reversal,REST,RIGHT,80,()->reversal.top==1,"switch takes control");
        check(reversal.points[1]==2,"reversal scores two");
        final Bout pin=new Bout();pin.control(0);
        until(pin,f("i",0,0),REST,60,()->pin.phase==Bout.Phase.PIN,"turn to exposure");
        until(pin,COVER,REST,120,()->pin.winner==0,"center cover pin");
        check(pin.finish.equals("Pin"),"pin finish");
        final Bout defend=new Bout();defend.control(0);defend.phase=Bout.Phase.PIN;defend.roll=96;defend.near=60;defend.flat=39;defend.grace=0;
        run(defend,REST,BRIDGE,1);
        check(defend.flat==0&&defend.winner<0,"bridge breaks count");
        until(defend,REST,BRIDGE,60,()->defend.phase==Bout.Phase.RIDE,"bridge returns to bottom");
        check(defend.points[0]==3,"near fall paid once");
        run(defend,REST,BRIDGE,60);
        check(defend.points[0]==3,"no duplicate near fall");
        b=new Bout();b.control(0);b.exit(0);b.exit(0);b.exit(0);
        check(b.points[1]==3&&b.winner==1&&b.finish.contains("Forfeit"),"exit penalties");
        b=new Bout();b.points[0]=15;b.tick(REST,REST);
        check(b.winner==0&&b.finish.equals("Technical fall"),"tech fall");
        b=new Bout();run(b,REST,REST,2400);check(b.winner<0,"tie overtime");
        b.score(1,1,"Escape");b.tick(REST,REST);check(b.winner==1,"sudden victory");
        System.out.println("All contextual wrestling checks passed");
    }
}
