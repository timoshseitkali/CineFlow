package kz.cineflow.presentation.ui;

import java.awt.*;
import java.io.File;
import java.net.URI;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import kz.cineflow.application.dto.Listing;
import kz.cineflow.domain.entity.*;
import static kz.cineflow.presentation.ui.Theme.*;

final class VideoPanel extends JPanel {
    private final JPanel stage=panel(new BorderLayout());
    private final Media media;
    private final IntConsumer record;
    private final JLabel now=label("",15,DARK);
    private final JButton[] buttons;
    private int episode;
    private ShortFilm film;
    private WebScreen browser;
    private File localFile;
    private JDialog fullscreen;

    VideoPanel(Media media,int initial,IntConsumer record){
        super(new BorderLayout(0,6));
        this.media=media;
        this.record=record;
        episode=initial;
        var header=panel(new BorderLayout());
        header.add(now);
        var actions=row();
        actions.add(link("Открыть свой MP4",this::choose));
        actions.add(link("Открыть отдельно",this::external));
        actions.add(link("На весь экран",this::expand));
        header.add(actions,BorderLayout.EAST);
        add(header,BorderLayout.NORTH);
        stage.setPreferredSize(new Dimension(912,513));
        stage.setBackground(Color.BLACK);
        add(stage);
        int count=media.sources().size();
        buttons=new JButton[count];
        if(media instanceof Series && Listing.of(media)==null){
            var episodes=panel(new GridLayout(0,8,5,5));
            for(int i=0;i<count;i++){
                int ep=i+1;
                buttons[i]=button("Серия "+ep,()->start(ep));
                episodes.add(buttons[i]);
            }
            while(episodes.getComponentCount()%8!=0)episodes.add(new JPanel());
            add(episodes,BorderLayout.SOUTH);
        }
        setBorder(BorderFactory.createEmptyBorder(6,27,12,27));
        preview();
    }
    private void title(){
        String kind=localFile!=null?localFile.getName():Listing.of(media)!=null?"Трейлер":
                media instanceof Series?"Серия "+episode:"Фильм";
        now.setText("  "+media.title()+"    /    "+kind);
        for(int i=0;i<buttons.length;i++)if(buttons[i]!=null){
            boolean selected=i+1==episode && localFile==null;
            buttons[i].setBackground(selected?LINK:SURFACE);
            buttons[i].setForeground(selected?PAPER:DARK);
        }
    }
    private void replace(JComponent component){
        stage.removeAll();stage.add(component);stage.revalidate();stage.repaint();
    }
    private void preview(){
        title();
        var listing=Listing.of(media);
        int banner=listing==null?-1:switch(listing.number()){case 1->0;case 2->1;case 19->2;default->-1;};
        JPanel cover=banner<0?new Art(Math.max(1,Art.index(media)),media.title(),true,513):new Marquee(banner,513);
        cover.setLayout(new GridBagLayout());
        var controls=stack();controls.setOpaque(false);
        if(banner<0 && listing!=null){
            cover=panel(new GridBagLayout());cover.setBackground(new Color(6,9,16));
            line(controls,Posters.cover(media,202,()->start(episode)));
        }
        var play=button(listing==null?"▶   Смотреть":"▶   Смотреть трейлер",()->start(episode));
        play.setFont(new Font("Dialog",Font.BOLD,17));
        play.setBorder(BorderFactory.createEmptyBorder(15,23,15,23));
        line(controls,play);cover.add(controls);replace(cover);
    }
    private void choose(){
        var picker=new JFileChooser();
        picker.setFileFilter(new FileNameExtensionFilter("Видео MP4","mp4","m4v"));
        if(picker.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File file=picker.getSelectedFile();
        if(!file.isFile()||!file.getName().matches("(?i).+\\.(mp4|m4v)")){JOptionPane.showMessageDialog(this,"Выберите MP4.");return;}
        stop();localFile=file;title();web(file.toURI());
    }
    void start(int ep){
        stop();episode=ep;localFile=null;title();
        String src=media.sources().get(ep-1);
        if(src.startsWith("media/")){
            film=new ShortFilm(Character.digit(src.charAt(10),10),()->record.accept(ep));
            replace(film);
        }else if(web(URI.create(src)))record.accept(ep);
    }
    private boolean web(URI uri){
        browser=new WebScreen();
        try{
            replace(browser.open(uri,this::error));return true;
        }catch(Exception|LinkageError ex){
            error("Плеер недоступен. Обновите зависимости Maven или нажмите «Открыть отдельно».");
            return false;
        }
    }
    private void error(String message){
        var text=label(message,14,DARK);text.setHorizontalAlignment(SwingConstants.CENTER);replace(text);
    }
    private void external(){
        try{
            String source=media.sources().get(episode-1);
            stop();
            if(localFile!=null)Desktop.getDesktop().open(localFile);
            else{
                if(source.startsWith("https://"))Desktop.getDesktop().browse(URI.create(source));
                else Desktop.getDesktop().open(new File(source));
                record.accept(episode);
            }
            localFile=null;preview();
        }catch(Exception ex){error("Не удалось открыть видео. Проверьте источник.");}
    }
    private void expand(){
        if(fullscreen!=null)return;
        fullscreen=new JDialog(SwingUtilities.getWindowAncestor(this));
        fullscreen.setUndecorated(true);
        fullscreen.setBounds(getGraphicsConfiguration().getBounds());
        fullscreen.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        fullscreen.addWindowListener(new java.awt.event.WindowAdapter(){
            public void windowClosing(java.awt.event.WindowEvent event){shrink();}
        });
        fullscreen.add(stage);
        fullscreen.add(button("Вернуться к карточке   ·   Esc",this::shrink),BorderLayout.SOUTH);
        fullscreen.getRootPane().registerKeyboardAction(e->shrink(),KeyStroke.getKeyStroke("ESCAPE"),WHEN_IN_FOCUSED_WINDOW);
        fullscreen.setVisible(true);
    }
    private void shrink(){
        if(fullscreen==null)return;
        fullscreen.remove(stage);fullscreen.dispose();fullscreen=null;
        add(stage);revalidate();repaint();
    }
    void stop(){
        if(film!=null){film.stop();film=null;}
        if(browser!=null){browser.close();browser=null;}
    }
    public void removeNotify(){stop();shrink();super.removeNotify();}
}
