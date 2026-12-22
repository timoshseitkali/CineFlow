package kz.cineflow.presentation.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.Map;
import java.util.HashMap;
import javax.swing.*;
import kz.cineflow.domain.entity.Media;

public final class Art extends JPanel {
    private static final Map<String,BufferedImage> cache=new HashMap<>();
    private final BufferedImage image;
    private final boolean wide;
    private final String title;

    public static int index(Media m){
        String s=m.sources().getFirst();
        return s.startsWith("media/") ? Character.digit(s.charAt(10),10) : 0;
    }

    public Art(int id, String title, boolean wide, int height){
        this.title=title;
        this.wide=wide;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(240,height));
        String file="/poster"+Math.max(id,1)+".jpg";
        image=id==0&&!wide?null:cache.computeIfAbsent(file,key->{
            try {return ImageIO.read(Art.class.getResource(key));}
            catch(IOException ex){throw new UncheckedIOException(ex);}
        });
    }

    @Override protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        int w=getWidth(),h=getHeight();
        if(image!=null){
            int area=wide?w*3/5:w;
            double scale=Math.max((double)area/image.getWidth(),(double)h/image.getHeight());
            int iw=(int)Math.ceil(scale*image.getWidth()),ih=(int)Math.ceil(scale*image.getHeight());
            g.setColor(new Color(16,16,16));g.fillRect(0,0,w,h);
            g.drawImage(image,w-area+(area-iw)/2,(h-ih)/(wide?4:2),iw,ih,null);
            if(wide){
                g.setPaint(new GradientPaint(w*.4f,0,new Color(16,16,16),w*.72f,0,new Color(16,16,16,0)));
                g.fillRect(0,0,w,h);
            }
        } else {
            Color accent=Color.getHSBColor(Math.floorMod(title.hashCode(),360)/360f,.65f,.65f);
            g.setPaint(new GradientPaint(0,0,accent,w,h,Color.BLACK));
            g.fillRect(0,0,w,h);
            g.setColor(new Color(255,225,166,140));
            for(int i=0;i<18;i++)g.drawOval(w/2-80-i*6,h/2-80-i*3,160+i*12,160+i*6);
            g.setFont(new Font("Serif",Font.BOLD,86));
            String initial=title.substring(0,title.offsetByCodePoints(0,1));
            g.drawString(initial,(w-g.getFontMetrics().stringWidth(initial))/2,h/2+25);
        }
        if(!wide){
            g.setPaint(new GradientPaint(0,h*.56f,new Color(0,0,0,0),0,h,new Color(0,0,0,228)));
            g.fillRect(0,0,w,h);
            g.setColor(Color.WHITE);
            int size=28;
            do {g.setFont(new Font("Serif",Font.BOLD,size--));}
            while(size>14&&g.getFontMetrics().stringWidth(title)>w-24);
            String name=title;
            while(name.length()>1&&g.getFontMetrics().stringWidth(name)>w-24) name=name.substring(0,name.length()-1);
            if(name.length()<title.length())name=name.substring(0,name.length()-1)+"…";
            g.drawString(name,(w-g.getFontMetrics().stringWidth(name))/2,h-25);
        }
        g.dispose();
    }
}
