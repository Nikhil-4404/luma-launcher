import java.io.*;
import java.util.Random;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.*;
import static java.lang.Math.*;

/** Offline renderer for Luma's twelve collections. No external input artwork. */
public class Wallpapers {
    static final String[] palettes={
      "101726 456B83 94BDC3 FFEDBA 0C1D32", "441D20 DA6E3A FFD596 FFF3DA 531E2F",
      "000000 0C0D11 3E4148 D4D4D4 000000", "071D22 35675D A3C4AA FFF6C9 071917",
      "4B243F C56A89 FFBEB8 FFF3E7 391F3D", "040F19 006482 54B9C7 C7FFE9 02141D",
      "090B28 453785 885DA3 FFBC9B 0D0928", "0A0725 721454 FA4582 FFB576 090623",
      "071532 3C5A94 9BB5EF F1FCFF 111B3F", "25152E B6504D FF9148 FFDC83 301431",
      "201D22 73533B C8A781 F8E9C9 17151A", "271517 9B3C26 E78836 FFDA72 291616"
    };
    final Random rng;
    final int theme,variant;
    final Color[] c=new Color[5];
    final Graphics2D g;
    final BufferedImage img;
    double x,y;
    Wallpapers(int t,int v){
        theme=t;variant=v;rng=new Random(811+t*103+v);
        String[] hex=palettes[t].split(" ");
        for(int i=0;i<5;i++){
            Color base=Color.decode("#"+hex[i]);
            float[] h=Color.RGBtoHSB(base.getRed(),base.getGreen(),base.getBlue(),null);
            c[i]=Color.getHSBColor(h[0]+new float[]{0,-.038f,.043f,-.064f,.085f}[v],h[1],h[2]);
        }
        img=new BufferedImage(1440,3200,BufferedImage.TYPE_INT_RGB);
        g=img.createGraphics();g.scale(4,4);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        x=new int[]{259,176,240,104,207}[v];y=new int[]{318,386,241,423,352}[v];
    }
    Color alpha(Color color,int a){return new Color(color.getRed(),color.getGreen(),color.getBlue(),a);}
    double r(){return rng.nextDouble();}
    void disc(double x,double y,double rad,Paint p){g.setPaint(p);g.fill(new Ellipse2D.Double(x-rad,y-rad,rad*2,rad*2));}
    void glow(double u,double v,float rad,Color a){disc(u,v,rad,new RadialGradientPaint((float)u,(float)v,rad,new float[]{0,1},new Color[]{a,alpha(a,0)}));}
    void sky(int end){
        g.setPaint(new LinearGradientPaint(0,0,25,end,new float[]{0,.4f,.84f,1},new Color[]{c[0],c[1],c[2],c[1]}));g.fillRect(0,0,360,800);
        for(int i=0;i<240;i++)disc(360*r(),r()*end*0.84,r()*.55,alpha(c[3],(int)(r()*165)));
    }
    void range(int layer,double level,boolean pines){
        double wave=r()*6.28,zig=0,tilt=(r()*.28+.1)*(layer%2==0?1:-1);
        double[] heights=new double[1481];Path2D.Double ridge=new Path2D.Double();ridge.moveTo(-5,810);
        for(int j=0;j<heights.length;j++){
            double a=j/4.-5;zig=zig*.95+(r()-.5)*1.65;
            double b=level+(a-180)*tilt+18*sin(a/57+wave)+8*sin(a/21+wave)+3*sin(a/9)+zig;
            heights[j]=b;ridge.lineTo(a,b);
        }
        ridge.lineTo(370,805);ridge.closePath();
        Color shade=blend(c[1],c[4],layer/5.);
        if(pines){
            g.setPaint(shade);
            for(int j=0;j<200;j++){
                int id=rng.nextInt(heights.length);double a=id*.25-5,b=heights[id]+5,h=(.26+r())*(layer*layer*4.4+15);
                Path2D.Double tree=new Path2D.Double();tree.moveTo(a,b-h);
                for(int dir:new int[]{1,-1}){
                    for(int q=0;q<52;q++){
                        double f=(dir==1?q:51-q)/51.;
                        tree.lineTo(a+dir*h*f*(.042+r()*.088),b-h*(1-f));
                    }
                }
                g.fill(tree);
            }
        }
        g.setPaint(new GradientPaint(0,(float)level-16,shade,0,(float)level+114,layer==5?c[4]:blend(c[2],c[4],layer*.17)));g.fill(ridge);
    }
    Color blend(Color a,Color b,double f){
        return new Color((int)(a.getRed()*(1-f)+b.getRed()*f),(int)(a.getGreen()*(1-f)+b.getGreen()*f),(int)(a.getBlue()*(1-f)+b.getBlue()*f));
    }
    void landscape(){
        sky((int)y+128);
        glow(x,y,183,alpha(c[3],118));disc(x,y,22+variant*6,c[3]);
        for(int l=0;l<6;l++)range(l,y+45+l*40,theme==3||theme==11);
        if(theme==4||theme==11){
            for(int i=0;i<215;i++){
                double a=r()*390,b=120+r()*590,s=r()*2.3;
                AffineTransform save=g.getTransform();g.translate(a,b);g.rotate(r()*3.14);
                g.setColor(alpha(c[i%2+2],(int)(r()*172)));g.fill(new Ellipse2D.Double(0,0,s*2.5,s));g.setTransform(save);
            }
        }
    }
    void silk(){
        g.setColor(c[0]);g.fillRect(0,0,360,800);
        for(int layer=0;layer<3;layer++){
            double a=130+r()*340,b=230+r()*310,o=r()*180-90;
            g.setStroke(new BasicStroke(.33f));
            for(int i=0;i<280;i++){
                double t=i/280.,j=layer%2==0?t:1-t;
                g.setColor(alpha(blend(c[3],c[1],t),(int)((1-t)*152)));
                g.draw(new CubicCurve2D.Double(-10,a+t*175,100+o,b+j*317,271+o,a-j*246,380,b-t*200));
            }
        }
    }
    void orbit(){
        g.setColor(c[0]);g.fillRect(0,0,360,800);
        glow(x,y,430,c[1]);glow(80,y+75,244,alpha(c[2],84));
        for(int i=0;i<1350;i++)disc(r()*360,r()*800,pow(r(),5)*.75+.05,alpha(Color.WHITE,(int)(r()*203)));
        double rad=57+11*variant;
        AffineTransform prev=g.getTransform();g.translate(x-25,y);g.rotate(-0.2-variant*.17);
        for(int k=0;k<2;k++){
            g.setStroke(new BasicStroke(.33f));
            for(int j=0;j<100;j++){
                double rr=rad*1.52+j*.34;
                g.setColor(alpha(c[3],rng.nextInt(140)));
                if(j<70||j>78)g.draw(new Arc2D.Double(-rr,-rr*.18,rr*2,rr*.36,180*k,180,Arc2D.OPEN));
            }
            if(k==0)disc(0,0,rad,new RadialGradientPaint(-62f,-105f,(float)rad+122,new float[]{0,.34f,.67f,1},new Color[]{c[3],c[2],c[1],c[0]}));
        }
        g.setTransform(prev);glow(x-96,y+142,22,c[3]);disc(x-96,y+142,2,Color.WHITE);
    }
    void skyline(){
        sky((int)y+88);glow(x,y,175,alpha(c[2],216));disc(x,y,74,c[3]);
        for(int i=0;i<9;i++){g.setColor(c[2]);g.fill(new Rectangle2D.Double(x-75,y+8*i,150,1+i*.63));}
        for(int l=0;l<4;l++)for(int u=-4;u<372;){
            int width=9+rng.nextInt(29),v=(int)(y+49-abs(u-x)*.49+l*79+r()*95);
            g.setColor(blend(c[1],c[4],.3+.23*l));g.fillRect(u,v,width,820-v);g.fillRect(u+6,v-11,1,14);
            for(int row=v+3;row<min(v+107,640);row+=5)for(int col=u+2;col<u+width-2;col+=4)if(r()<.26){
                g.setColor(alpha(r()<.5?c[3]:Color.CYAN,90+rng.nextInt(144)));g.fillRect(col,row,2,2);
            }
            u+=width;
        }
    }
    void render(){
        switch(theme){
            case 2,5,8,10 -> silk();
            case 6 -> orbit();
            case 7 -> skyline();
            default -> landscape();
        }
        if(theme!=2){
            g.setPaint(new GradientPaint(0,12,alpha(c[0],121),0,400,alpha(c[0],0)));g.fillRect(0,0,360,440);
        }
        g.dispose();
    }
    void save(String key) throws Exception{
        File dir=new File("app/src/main/assets/walls");dir.mkdirs();
        File thumbs=new File("app/src/main/assets/thumbs");thumbs.mkdirs();
        BufferedImage thumb=new BufferedImage(216,480,BufferedImage.TYPE_INT_RGB);
        Graphics2D tg=thumb.createGraphics();
        tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        tg.drawImage(img,0,0,216,480,null);tg.dispose();
        ImageIO.write(thumb,"jpg",new File(thumbs,key+".jpg"));
        ImageWriter writer=ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam opts=writer.getDefaultWriteParam();
        opts.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);opts.setCompressionQuality(.94f);
        try(var output=ImageIO.createImageOutputStream(new File(dir,key+".jpg"))){
            writer.setOutput(output);writer.write(null,new IIOImage(img,null,null),opts);
        }finally{writer.dispose();}
    }
    public static void main(String[] args)throws Exception{
        for(int t=0;t<12;t++)for(int v=0;v<5;v++){
            Wallpapers w=new Wallpapers(t,v);w.render();w.save(String.valueOf(t*5+v));
        }
    }
}
