package kz.cineflow.presentation.ui;

import java.awt.*;
import java.io.*;
import java.util.zip.*;
import javax.swing.*;
import javax.imageio.ImageIO;
import static kz.cineflow.presentation.ui.Theme.*;

final class ShortFilm extends JPanel {
    final JSlider timeline=new JSlider(0,83,0);
    final JButton pause=button("Пауза",this::toggle);
    final JLabel time=label("00:00 / 00:07",13,DARK);
    private final Image[] frames=new Image[84];
    private final Timer clock=new Timer(83,e->tick());
    private volatile boolean closed;
    ShortFilm(int number,Runnable ready){
        super(new BorderLayout());
        var view=new JPanel(){
            protected void paintComponent(Graphics g){
                super.paintComponent(g);
                int w=Math.min(getWidth(),getHeight()*16/9),h=w*9/16;
                g.drawImage(frames[timeline.getValue()],(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
            }
        };
        view.setBackground(Color.BLACK);add(view);
        var controls=panel(new BorderLayout(12,0));
        controls.add(pause,BorderLayout.WEST);controls.add(timeline);controls.add(time,BorderLayout.EAST);
        add(controls,BorderLayout.SOUTH);
        timeline.setBackground(PAPER);
        timeline.addChangeListener(e->{
            time.setText("00:0"+(timeline.getValue()==83?7:timeline.getValue()/12)+" / 00:07");
            view.repaint();
        });
        pause.setEnabled(false);
        new SwingWorker<Void,Void>(){
            protected Void doInBackground()throws Exception{
                try(var zip=new ZipInputStream(ShortFilm.class.getResourceAsStream("/clips.zip"))){
                    for(ZipEntry entry;(entry=zip.getNextEntry())!=null&&!closed;){
                        String name=entry.getName();
                        if(name.startsWith(number+"-"))frames[Integer.parseInt(name.substring(2,5))-1]=ImageIO.read(zip);
                    }
                }
                for(Image frame:frames)if(frame==null)throw new IOException();
                return null;
            }
            protected void done(){
                if(closed)return;
                try{get();pause.setEnabled(true);view.repaint();clock.start();ready.run();}
                catch(Exception e){time.setText("Видео недоступно");}
            }
        }.execute();
    }
    private void tick(){
        if(timeline.getValueIsAdjusting())return;
        if(timeline.getValue()==83){clock.stop();pause.setText("Повторить");}
        else timeline.setValue(timeline.getValue()+1);
    }
    private void toggle(){
        if(clock.isRunning()){clock.stop();pause.setText("Продолжить");}
        else{if(timeline.getValue()==83)timeline.setValue(0);clock.start();pause.setText("Пауза");}
    }
    void stop(){closed=true;clock.stop();}
}
