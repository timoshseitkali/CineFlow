package kz.cineflow.infrastructure.repository;

import java.util.*;
import kz.cineflow.domain.entity.*;
import kz.cineflow.domain.repository.*;

public final class DemoRepository implements Catalog,Accounts {
    private final Map<String,Entry> users=new HashMap<>();
    private final Map<Integer,Media> titles=new LinkedHashMap<>();
    private final Map<Integer,Map<Integer,Activity>> states=new HashMap<>();
    private int next=1;

    public DemoRepository(){
        kz.cineflow.application.dto.Listing.ALL.forEach(row->save(row.media()));
        save(new Movie(0,"Линия горизонта","Природа",2026,List.of("media/clip1.mp4")));
        save(new Series(0,"Орбиты","Космос",2025,List.of("media/clip2.mp4","media/clip3.mp4")));
        save(new Movie(0,"Полярная ночь","Космос",2024,List.of("media/clip3.mp4")));
        seedComments();
    }
    public Entry find(String name){return users.get(name);}
    public void register(String name,String hash){
        if(users.containsKey(name)) throw new IllegalArgumentException("Логин занят.");
        users.put(name,new Entry(new User(users.size()+1,name,users.isEmpty()),hash));
    }
    public List<Media> all(){return List.copyOf(titles.values());}
    public void save(Media m){
        for(Media old:titles.values())
            if(old.id()!=m.id() && old.title().equalsIgnoreCase(m.title()) && old.year()==m.year())
                throw new IllegalArgumentException("Такая запись уже есть.");
        int id=m.id()==0?next++:m.id();
        titles.put(id,Media.create(id,m.title(),m.genre(),m.year(),m instanceof Series,m.sources()));
        states.values().forEach(map->map.computeIfPresent(id,(k,a)->a.episode()>m.sources().size()
                ?new Activity(a.favorite(),a.stars(),a.review(),0,0):a));
    }
    public void delete(int id){ messages.values().removeIf(m->m.title()==id); titles.remove(id); states.values().forEach(map->map.remove(id)); }
    public Map<Integer,Activity> activity(int user){return Map.copyOf(states.getOrDefault(user,Map.of()));}
    public void update(int user,int title,Activity a){states.computeIfAbsent(user,k->new HashMap<>()).put(title,a);}
    private int sequence;
    private final Map<Integer,Comment> messages=new LinkedHashMap<>();
    private final Map<Integer,Set<Integer>> votes=new HashMap<>();

    private void add(int title,int parent,String who,String body,String spoiler,long posted){
        messages.put(++sequence,new Comment(sequence,title,parent,who,body,spoiler,posted,0,false));
        votes.put(sequence,new HashSet<>());
    }
    public List<Comment> comments(int user,int title){
        return messages.values().stream().filter(m->m.title()==title).map(m->{
            var likes=votes.get(m.id());
            return new Comment(m.id(),title,m.parent(),m.author(),m.body(),m.spoiler(),m.posted(),likes.size(),likes.contains(user));
        }).toList();
    }
    public void post(int user,int title,int parent,String body,String spoiler){
        if(!titles.containsKey(title) || parent!=0 && (!messages.containsKey(parent)||messages.get(parent).title()!=title))
            throw new IllegalArgumentException("Обсуждение не найдено.");
        var author=users.values().stream().map(Entry::user).filter(u->u.id()==user).findFirst().orElseThrow();
        add(title,parent,author.login(),body,spoiler,System.currentTimeMillis());
    }
    public void vote(int user,int comment,boolean support){
        if(support) votes.get(comment).add(user); else votes.get(comment).remove(user);
    }
    private static long sampleTime(int title,int position){
        // Отдельный день для каждого сообщения. Ответ идёт после исходной реплики.
        int slot=(title*17)%27;
        int days=switch(position){
            case 1 -> 2*slot;
            case 2 -> 2*slot+1;
            default -> (position-1)*27 + (slot+position*7)%27;
        };
        int minutes=8*60+(days*337+title*53+position*19)%875;
        return java.time.LocalDate.of(2026,8,9).plusDays(days).atStartOfDay()
            .plusMinutes(minutes).atZone(java.time.ZoneId.of("Asia/Almaty")).toInstant().toEpochMilli();
    }
    private void seedComments(){
        String[] names={"Алия","Данияр","Ника","Марат","Лейла","Ермек","Вера","Тимур","София","Арман","Амина"};
        try(var input=new java.io.BufferedReader(new java.io.InputStreamReader(
                DemoRepository.class.getResourceAsStream("/discussion.txt"),java.nio.charset.StandardCharsets.UTF_8))){
            for(String row:input.lines().toList()){
                var v=row.split("[|]");
                int title=titles.values().stream().filter(m->m.title().equals(v[0])).findFirst().orElseThrow().id();
                int root=sequence+1;
                for(int i=1;i<=5;i++){
                    String author="@"+names[(title*3+i)%names.length];
                    add(title,i==2?root:0,author,v[i],i==5?v[6]:"",sampleTime(title,i));
                }
                for(int i=0;i<4;i++){
                    var reply=v[7+i].split("~",2);
                    String author="@"+reply[0];
                    long time=java.time.LocalDate.of(2026,12,21).minusDays(3-i)
                        .atTime(9,0).plusMinutes((title*181+i*327)%800)
                        .atZone(java.time.ZoneId.of("Asia/Almaty")).toInstant().toEpochMilli();
                    add(title,0,author,reply[1],"",time);
                }
            }
        }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
}
