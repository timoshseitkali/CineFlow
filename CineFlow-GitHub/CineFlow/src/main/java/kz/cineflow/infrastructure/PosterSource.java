package kz.cineflow.infrastructure;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

public final class PosterSource {
    private static final HttpClient client=HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(6)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static byte[] read(String url,int limit) throws Exception{
        var req=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
            .header("User-Agent","CineFlow/1.0 (educational Java desktop catalog)").build();
        var res=client.send(req,HttpResponse.BodyHandlers.ofInputStream());
        try(var stream=res.body()){
            if(res.statusCode()!=200)throw new IOException("HTTP "+res.statusCode());
            var bytes=stream.readNBytes(limit+1);
            if(bytes.length>limit)throw new IOException("Слишком большой файл");
            return bytes;
        }
    }
    public static BufferedImage load(String article) throws IOException {
        try{
            String json=new String(read("https://en.wikipedia.org/api/rest_v1/page/summary/"+article,300000),
                java.nio.charset.StandardCharsets.UTF_8);
            var match=Pattern.compile("\"thumbnail\"\\s*:\\s*\\{[^}]*?\"source\"\\s*:\\s*\"(https://upload[.]wikimedia[.]org/[^\"]+)\"").matcher(json);
            if(!match.find())throw new IOException();
            var image=ImageIO.read(new ByteArrayInputStream(read(match.group(1),4000000)));
            if(image==null)throw new IOException();
            return image;
        }catch(Exception e){
            if(e instanceof InterruptedException)Thread.currentThread().interrupt();
            throw new IOException("Иллюстрация недоступна. Откройте статью или используйте встроенную афишу.",e);
        }
    }
}
