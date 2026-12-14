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
        System.out.println("Bout checks passed");
    }
}
