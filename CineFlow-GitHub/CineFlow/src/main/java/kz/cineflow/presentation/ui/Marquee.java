package kz.cineflow.presentation.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.HashMap;

final class Marquee extends JPanel {
    private static final HashMap<Integer,BufferedImage> images=new HashMap<>();
    private final BufferedImage image;
    Marquee(int number,int height){
        super(null);
        image=images.computeIfAbsent(number,i->{
            try{return ImageIO.read(Marquee.class.getResource("/feature"+i+".jpg"));}
            catch(IOException e){throw new UncheckedIOException(e);}
        });
        setPreferredSize(new Dimension(966,height));
    }
    void place(JComponent c,int x,int y,int w,int h){c.setBounds(x,y,w,h);add(c);}
    protected void paintComponent(Graphics graphics){
        super.paintComponent(graphics);
        var g=(Graphics2D)graphics.create();
        int w=getWidth(),h=getHeight();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.clip(new java.awt.geom.RoundRectangle2D.Double(0,0,w,h,28,28));
        int ih=Math.max(h,w*image.getHeight()/image.getWidth());
        int iw=Math.max(w,ih*image.getWidth()/image.getHeight());
        g.drawImage(image,(w-iw)*85/100,(h-ih)/2,iw,ih,null);
        if(h>120){
            g.setPaint(new GradientPaint(0,0,new Color(4,10,22,210),w*.69f,0,new Color(4,10,22,0)));
            g.fillRect(0,0,w,h);
        }
        g.dispose();
    }
}
