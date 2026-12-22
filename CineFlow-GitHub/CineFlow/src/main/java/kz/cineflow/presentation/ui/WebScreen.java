package kz.cineflow.presentation.ui;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;
import javax.swing.*;

// Отложенная загрузка JavaFX позволяет показать встроенные короткие ролики даже без WebView.
final class WebScreen implements AutoCloseable {
    private Object engine;
    private volatile boolean closed;
    private HttpServer local;
    private Path page;
    private static Class<?> fx(String type) throws ClassNotFoundException {
        return Class.forName("javafx."+type);
    }
    private static void later(Runnable task) throws ReflectiveOperationException {
        fx("application.Platform").getMethod("runLater",Runnable.class).invoke(null,task);
    }
    static String youtube(URI uri){
        String host=uri.getHost();
        if(host==null)return null;
        String id=null;
        if(host.equalsIgnoreCase("youtu.be"))id=uri.getPath().substring(Math.min(1,uri.getPath().length()));
        else if(Set.of("youtube.com","www.youtube.com","m.youtube.com").contains(host.toLowerCase(Locale.ROOT))){
            if(uri.getPath().startsWith("/embed/"))id=uri.getPath().substring(7);
            else for(String field:Objects.toString(uri.getQuery(),"").split("&"))
                if(field.startsWith("v="))id=field.substring(2);
        }
        return id!=null && id.matches("[A-Za-z0-9_-]{11}")?id:null;
    }
    private String document(URI src)throws IOException{
        String id=youtube(src);
        String css="<meta charset=utf-8><style>body{margin:0;background:#000;color:white;font:16px sans-serif}iframe,video{width:100%;height:100%;border:none}</style>";
        if(id==null){
            String escaped=src.toASCIIString().replace("&","&amp;").replace("\"","&quot;").replace("<","&lt;");
            page=Files.createTempFile("cineflow-screen-", ".html");
            Files.writeString(page,css+"<video controls autoplay playsinline src=\""+escaped+"\" onerror=\"document.body.textContent='Видео недоступно. Проверьте формат MP4 или откройте источник отдельно.'\"></video>");
            return page.toUri().toASCIIString();
        }
        // Одна локальная HTML-страница даёт плееру YouTube адрес источника запроса.
        local=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        String path="/"+UUID.randomUUID();
        byte[] html=(css+"<iframe referrerpolicy='strict-origin-when-cross-origin' allow='autoplay; fullscreen' allowfullscreen src='https://www.youtube.com/embed/"+id+"?autoplay=1&playsinline=1&rel=0'></iframe>").getBytes(StandardCharsets.UTF_8);
        local.createContext(path,x->{
            try(x){
                x.getResponseHeaders().set("Content-Type","text/html; charset=utf-8");
                x.sendResponseHeaders(200,html.length);
                x.getResponseBody().write(html);
            }
        });
        local.start();
        return "http://127.0.0.1:"+local.getAddress().getPort()+path;
    }
    JComponent open(URI uri,Consumer<String> error)throws Exception{
        var panel=fx("embed.swing.JFXPanel").getConstructor().newInstance();
        String url=document(uri);
        later(()->{
            if(closed)return;
            try{
                fx("application.Platform").getMethod("setImplicitExit",boolean.class).invoke(null,false);
                var web=fx("scene.web.WebView").getConstructor().newInstance();
                engine=web.getClass().getMethod("getEngine").invoke(web);
                var scene=fx("scene.Scene").getConstructor(fx("scene.Parent")).newInstance(web);
                panel.getClass().getMethod("setScene",fx("scene.Scene")).invoke(panel,scene);
                engine.getClass().getMethod("load",String.class).invoke(engine,url);
            }catch(Exception|LinkageError e){
                SwingUtilities.invokeLater(()->{if(!closed)error.accept("Не удалось запустить WebView. Откройте отдельно или обновите Maven.");});
            }
        });
        return (JComponent)panel;
    }
    public void close(){
        closed=true;
        if(local!=null)local.stop(0);
        if(page!=null)try{Files.deleteIfExists(page);}catch(IOException e){page.toFile().deleteOnExit();}
        try{
            later(()->{
                if(engine!=null)try{engine.getClass().getMethod("load",String.class).invoke(engine,"about:blank");}
                catch(ReflectiveOperationException ignored){}
            });
        }catch(ReflectiveOperationException|LinkageError ignored){}
    }
}
