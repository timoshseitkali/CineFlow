package kz.cineflow.presentation.ui;
import java.awt.*;
import javax.swing.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import kz.cineflow.infrastructure.repository.*;
public class PlayerTest{
 static VideoPanel player;
 static BlockingQueue<Integer> queue=new LinkedBlockingQueue<>();
 static ShortFilm f;
 static <T> T find(Container p,Class<T> type){
   if(type.isInstance(p))return type.cast(p);
   for(Component c:p.getComponents())if(c instanceof Container sub){
     T result=find(sub,type);if(result!=null)return result;
   }
   return null;
 }
 static void require(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
   var repo=new DemoRepository();
   for(int i:new int[]{1,2,3}){
     int ep=i==1?1:i-1;
     SwingUtilities.invokeAndWait(()->{
       if(i<3)player=new VideoPanel(repo.all().get(i==1?24:25),1,queue::add);
       player.start(ep);
     });
     require(queue.poll(6,TimeUnit.SECONDS)==ep);
     Thread.sleep(450);
     SwingUtilities.invokeAndWait(()->{
       f=find(player,ShortFilm.class);require(f.timeline.getValue()>0);
       f.pause.doClick();f.timeline.setValue(44);
     });
     Thread.sleep(220);
     SwingUtilities.invokeAndWait(()->{require(f.timeline.getValue()==44);f.pause.doClick();});
     Thread.sleep(330);
     SwingUtilities.invokeAndWait(()->{require(f.timeline.getValue()>44);player.stop();});
   }
   for(var item:kz.cineflow.application.dto.Listing.ALL)require(item.video().equals(WebScreen.youtube(java.net.URI.create(item.url()))));
   System.out.println("All clips, pause, seek, resume, episode change and 24 video IDs OK");
 }
}
