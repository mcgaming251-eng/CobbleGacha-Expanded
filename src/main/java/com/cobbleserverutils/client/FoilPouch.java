package com.cobbleserverutils.client;

/** Units are millimetres relative to a 100 mm pouch. Positive Z faces the viewer. */
public final class FoilPouch {
    static final int COLS=96;
    static final int[] ROWS={0,4,7,12,24,32,35,38,40,43,48,55,64,77,95,119,154,202,268,334,382,417,441,459,472,481,488,493,496,498,501,504,512,524,529,532,536};
    static final int CUT=8;
    static final int W=COLS+1, N=W*ROWS.length;
    static final class Point {
        float x,y,z,u,v,nx,ny,nz;
        float sx,sy,depth;
        int light,shine;
    }
    // The extra rows are coincident with the body until the tear advances.
    final Point[] points=new Point[2*(N+(CUT+1)*W)];
    final int[] triangles=new int[2*(ROWS.length-1)*COLS*6];
    private static double sat(double a){return Math.max(0,Math.min(1,a));}
    private static double ease(double a){double f=sat(a);return f*f*(3-2*f);}
    private static double sq(double x){return x*x;}
    public FoilPouch(){
        int face=0;
        for(int layer=0;layer<2;layer++){
            int start=layer*N,side=layer==0?1:-1;
            for(int j=0;j<ROWS.length;j++)for(int i=0;i<W;i++){
                double s=i/48.0-1, v=ROWS[j], end=Math.min(v,536-v);
                double lift=ease((end-36)/51), edge=Math.abs(s);
                double round=Math.sqrt(Math.max(0,1-Math.pow(edge,8)));
                double crease=Math.sin(35*s+end*.14)*.85+Math.sin(54*s-end*.21)*.52;
                double corner=ease((edge-.32)*1.5)*Math.exp(-sq((end-65)/44));
                double pleat=(i%2==0?-.23:.23)*(1-ease((end-32)/25));
                double bead=end==4||end==35?.32:end==7||end==38?-.19:0;
                Point p=new Point();
                p.x=(float)(50*s*(1-.055*lift)+Math.sin(v*.063)*edge*.36*lift);
                p.y=(float)((v-268)*100/384+Math.signum(v-268)*(end==0&&i%2==0?.52:0)
                    +(.31*Math.sin(s*7)+.13*Math.cos(s*17))*(1-lift));
                p.z=(float)(pleat+Math.sin(s*9)*.48*(1-lift)+side*round*ease(end/4)*
                    Math.max(.17,.52+bead+lift*(9.6-1.7*s*s)+crease*corner*2.4));
                if(p.z==0)p.z=0f;
                p.u=(float)((layer==0?i/(double)COLS:2-i/(double)COLS)*.4988+.0012);
                p.v=(float)((v+.4)/537);
                points[start+j*W+i]=p;
            }
            for(int j=0;j<ROWS.length;j++)for(int i=0;i<W;i++){
                int idx=start+j*W+i;
                Point a=points[idx],l=points[i==0?idx:idx-1],r=points[i==COLS?idx:idx+1];
                Point top=points[j==0?idx:idx-W],bottom=points[j==ROWS.length-1?idx:idx+W];
                double dx=(r.z-l.z)/(r.x-l.x),dy=(bottom.z-top.z)/(bottom.y-top.y);
                if(j<CUT||j>=ROWS.length-1-CUT)dx+=.29*(i%2==0?-1:1);
                double inv=side/Math.sqrt(1+dx*dx+dy*dy);
                a.nx=(float)(-dx*inv);a.ny=(float)(-dy*inv);a.nz=(float)inv;
                if(j<=CUT){
                    Point copy=new Point();
                    copy.x=a.x;copy.y=a.y;copy.z=a.z;copy.u=a.u;copy.v=a.v;
                    copy.nx=a.nx;copy.ny=a.ny;copy.nz=a.nz;
                    points[2*N+layer*(CUT+1)*W+j*W+i]=copy;
                }
                if(i==COLS||j==ROWS.length-1)continue;
                int k=j<CUT?2*N+layer*(CUT+1)*W+j*W+i:idx;
                int b=k+(layer==0?1:W),c=k+(layer==0?W:1);
                if(layer==1){
                    triangles[face++]=k;triangles[face++]=b;triangles[face++]=k+W+1;
                    triangles[face++]=k;triangles[face++]=k+W+1;triangles[face++]=c;
                }else{
                    triangles[face++]=k;triangles[face++]=b;triangles[face++]=c;
                    triangles[face++]=c;triangles[face++]=b;triangles[face++]=k+W+1;
                }
            }
        }
    }
    void project(double t,boolean still){
        double m=still?0:1,fly=m*sat((t-3.30)/.55),rip=m*ease((t-2.76)/.54);
        double yaw=.27+m*(.39*Math.sin(3.5*t)+1.45*ease((.97-t)/.66));
        double pitch=m*(.14*Math.sin(t*5)+.23*ease((1-t)/.52));
        double tiltX=Math.sin(pitch),tiltZ=Math.cos(pitch);
        double co=Math.cos(yaw),si=Math.sin(yaw);
        double puff=1+.48*ease((t-2.44)/.82);
        for(int i=0;i<points.length;i++){
            Point p=points[i];
            boolean strip=i>=2*N;
            double x=p.x,y=p.y,z=p.z*puff;
            double peel=strip?ease((rip*1.4-(x+50)/100)/.4):0;
            if(strip){
                y-=peel*(7+28*rip);z+=peel*(7+6*rip);
                x+=peel*rip*rip*48;
                y+=peel*x*.27;
                x+=fly*110;
                y-=fly*180;
            }else{
                double edge=ease((rip*1.4-(x+50)/100)/.4)*ease((-y-43)/16)*Math.max(0,1-x*x/2500);
                z+=edge*(i<N?9:-9);
                y+=edge*(i<N?5:-4);
            }
            if(!strip && fly>0){
                y+=fly*(115*fly-54);
                z+=Math.sin(x*.08+5*fly)*17*fly;
                x*=1-.66*fly;
            }
            double tx=x*co+z*si,tz=z*co-x*si;
            double ty=y*tiltZ-tz*tiltX;
            tz=tz*tiltZ+y*tiltX;
            double k=395/(395-tz);
            p.sx=(float)(tx*k);p.sy=(float)(ty*k);p.depth=(float)tz;
            double nx=p.nx*co+p.nz*si,nz=p.nz*co-p.nx*si;
            double ny=p.ny*tiltZ-nz*tiltX;
            nz=nz*tiltZ+p.ny*tiltX;
            double light=.67+.33*sat(.83*nz-.38*nx-.43*ny);
            double stripe=nx+.13*ny+tx*.004;
            double spec=.41*Math.exp(-sq((stripe+.43)*10))+.26*Math.exp(-sq((stripe-.65)*14))
                +.15*Math.exp(-sq((ny+.46)*8))+.29*sq(1-sat(nz));
            p.light=(int)(255*light);
            p.shine=(int)(255*sat(spec));
        }
    }
    boolean inner(int f){
        int j=triangles[f];
        return j>=N+CUT*W && j<N+(CUT+6)*W;
    }
    boolean visible(int f){
        Point a=points[triangles[f]],b=points[triangles[f+1]],c=points[triangles[f+2]];
        return (b.sx-a.sx)*(c.sy-a.sy)>(b.sy-a.sy)*(c.sx-a.sx);
    }
}



