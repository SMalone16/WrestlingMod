package club;
public class Check {
    static Bout.Frame key(char c){
        int k=Bout.KEYS.indexOf(c);
        return new Bout.Frame(k<0?0:1<<k,0,0,0,0);
    }
    static void run(Bout b,char a,char d,int ticks){
        while(ticks-->0)b.tick(key(a),key(d));
    }
    public static void main(String[] args){
        assert Bout.ring(5,0) && Bout.ring(-4,3) && !Bout.ring(0,0);
        assert !Bout.outside(5,2) && Bout.outside(5,3) && Bout.outside(-6,0);
        Bout test=new Bout();
        test.ticks=512;
        test.control(0);
        test.flat=16;
        test.exit(0);
        assert test.points[1]==1 && test.top==-1 && test.flat==0 && test.ticks==512;
        test.exit(1);
        test.exit(0);
        assert test.points[0]==1 && test.points[1]==3 && test.winner==-1;
        test.exit(0);
        assert test.winner==1 && test.points[1]==3 && test.finish.contains("Forfeit");
        test=new Bout();
        test.ticks=2401;
        test.exit(1);
        assert test.winner==0;
        Bout b=new Bout();
        run(b,'j','j',60);
        assert b.top==-1 && b.edge==0;
        b=new Bout();
        run(b,'m',' ',32);
        assert b.top==0 && b.points[0]==3;
        run(b,'i',' ',38);
        System.out.println("Exposure "+b.roll);
        assert b.roll>55;
        run(b,'m',' ',60);
        assert b.winner==0 && b.finish.equals("Pin");
        b=new Bout(); b.control(0);
        run(b,'i','i',60);
        assert Math.abs(b.roll)<1;
        run(b,' ','m',40);
        assert b.points[1]>=1;
        b=new Bout(); b.control(0);
        run(b,' ',',',38);

        assert b.top==1 && b.points[1]==2;
        b=new Bout(); b.control(0);
        run(b,'g',' ',130);
        assert b.winner<0 && b.near>=80;
        run(b,' ',' ',40);
        assert b.points[0]==4;
        b=new Bout(); b.points[0]=12;
        run(b,'j',' ',44);
        assert b.finish.equals("Technical fall");
        b=new Bout(); run(b,' ',' ',2400);
        assert b.winner==-1;
        run(b,' ','j',50);
        assert b.winner==1 && b.finish.equals("Sudden victory");
        for(int n=2;n<=4;n++){
            b=new Bout(); b.control(0); b.near=20*n;
            run(b,' ',' ',1);
            assert b.points[0]==n;
            b.near=80; run(b,' ',' ',1);
            assert b.points[0]==n;
        }
        b=new Bout(); b.control(0); b.flat=39; b.roll=98;
        run(b,' ','m',1);
        assert b.flat==0 && b.winner<0;
        b=new Bout();
        run(b,'g','l',80);
        assert b.top==-1 && Math.abs(b.edge)<.001;
        for(int dir:new int[]{-1,1}){
            b=new Bout();
            Bout.Frame drive=new Bout.Frame(key(dir>0?'i':'y').keys(),0,0,dir,0);
            for(int t=0;t<60 && b.top<0;t++)b.tick(drive,key(' '));
            System.out.println(b.call+" "+b.body[1].balance);
            assert b.position(0)==Bout.Position.LIFT && b.position(1)==Bout.Position.AIR;
            run(b,' ',' ',13);
            assert b.roll*dir>55 && b.near==0;
            run(b,' ','m',1);
            assert b.position(1)==Bout.Position.BRIDGE;
        }
        b=new Bout();
        run(b,'m','j',6);
        assert b.position(0)==Bout.Position.SHOT && b.position(1)==Bout.Position.SPRAWL;
        b=new Bout(); b.control(0); b.roll=99;
        run(b,'m',' ',5);
        assert b.position(0)==Bout.Position.COVER && b.position(1)==Bout.Position.FLAT;
        b=new Bout(); b.control(0);
        for(int t=0;t<50 && b.top==0;t++)run(b,' ',',',1);
        assert b.position(1)==Bout.Position.SWITCH && b.position(0)==Bout.Position.ROLLED;
        run(b,' ',' ',11);
        assert b.position(0)==Bout.Position.BELLY && b.position(1)==Bout.Position.RIDE;
        run(b,'m',' ',27);
        assert b.position(0)==Bout.Position.RISE && b.position(1)==Bout.Position.RELEASE;
        b=new Bout();
        Bout.Frame circle=new Bout.Frame(key('i').keys(),0,0,1,0);
        while(b.top<0 && b.ticks<60)b.tick(circle,key(' '));
        assert b.action==Bout.Action.THROW;
        run(b,' ','m',13);
        assert Math.abs(b.roll)<55 && b.near==0;
        System.out.println("Bout checks passed");
    }
}
