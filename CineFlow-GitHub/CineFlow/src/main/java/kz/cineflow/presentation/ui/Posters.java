package kz.cineflow.presentation.ui;

import kz.cineflow.application.dto.Listing;
import kz.cineflow.domain.entity.Media;
import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.imageio.ImageIO;
import java.io.IOException;

final class Posters {
    private static final Map<String,ImageIcon> cache=new HashMap<>();
    static JButton cover(Media m,int width,Runnable click){
        Listing r=Listing.of(m);
        String key=r==null?"poster"+Art.index(m):"art"+r.number();
        JButton b=Theme.button("",click);
        b.setBorder(null);
        b.setPreferredSize(new Dimension(width,width*3/2));
        if(key.equals("poster0")){
            b.setText(m.title().substring(0,1));
            b.setFont(new Font("Serif",Font.BOLD,50));
            b.setBackground(Color.getHSBColor(Math.floorMod(m.title().hashCode(),360)/360f,.6f,.55f));
        }else b.setIcon(cache.computeIfAbsent(key+"-"+width,k->{
            try {
                var img=ImageIO.read(Posters.class.getResource("/"+key+".jpg"));
                return new ImageIcon(img.getScaledInstance(width,width*3/2,Image.SCALE_SMOOTH));
            }catch(IOException e){throw new IllegalStateException(e);}
        }));
        b.setToolTipText(m.title());
        return b;
    }
}
