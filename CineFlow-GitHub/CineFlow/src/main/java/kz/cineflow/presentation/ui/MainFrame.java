package kz.cineflow.presentation.ui;

import java.awt.*;
import java.util.List;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.time.*;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import kz.cineflow.application.dto.*;
import kz.cineflow.domain.entity.*;
import kz.cineflow.presentation.controller.CinemaController;
import static kz.cineflow.presentation.ui.Theme.*;

public final class MainFrame extends JPanel {
    private final CinemaController controller;
    private final boolean demo;
    private final JLabel status=label("",13,MUTED);
    private final JTextField search=new JTextField(15);
    private List<Card> cards=List.of();
    private User user;
    private int mode,slide,feature;
    private boolean hideAd;
    private String selectedGenre,section="Все";
    private JScrollPane scroll;
    private static final int WIDTH_PX=966;

    public MainFrame(CinemaController controller,boolean demo){
        super(new BorderLayout());
        this.controller=controller;
        this.demo=demo;
        search.addActionListener(e->render());
        login();
    }
    public void open(){
        JFrame frame=new JFrame("CineFlow  /  Сейтқали Темірлан  •  "+(demo?"Локально":"FreeDB"));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(this);
        frame.setSize(1140,790);
        frame.setLocationRelativeTo(null);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
        frame.setVisible(true);
    }
    private void showPage(JComponent page){
        removeAll();
        var bar=panel(new BorderLayout());
        bar.setBackground(PAPER);
        bar.setBorder(new EmptyBorder(5,22,5,22));
        var brand=button("▶  CineFlow",()->{if(user!=null)choose(0,"Все");});
        brand.setContentAreaFilled(false);brand.setForeground(LINK);
        brand.setFont(new Font("Dialog",Font.BOLD,21));
        bar.add(brand,BorderLayout.WEST);
        if(user!=null){
            var menu=row();menu.setOpaque(false);
            menu.add(link("Обновить",this::refresh));
            menu.add(link("Досмотреть",()->choose(2,"Все")));
            menu.add(link("Закладки",()->choose(1,"Все")));
            menu.add(link("Профиль   /   "+user.login(),this::profile));
            if(user.admin())menu.add(link("+ Добавить",()->edit(null)));
            menu.add(link("Выйти",()->{controller.logout();login();}));
            for(Component c:menu.getComponents()) c.setForeground(Color.WHITE);
            bar.add(menu,BorderLayout.EAST);
        }
        add(bar,BorderLayout.NORTH);
        if(user==null)add(page);
        else {
            var center=panel(new GridBagLayout());
            center.setBackground(PAPER);
            var g=new GridBagConstraints();
            g.anchor=GridBagConstraints.NORTH;g.weighty=1;
            page.setPreferredSize(new Dimension(WIDTH_PX,page.getPreferredSize().height));
            center.add(page,g);
            scroll=new JScrollPane(center);
            scroll.setBorder(null);scroll.getVerticalScrollBar().setUnitIncrement(26);
            add(scroll);
        }
        status.setBorder(new EmptyBorder(5,18,5,18));
        add(status,BorderLayout.SOUTH);
        revalidate();repaint();
    }
    private <T> void runTask(Callable<T> task,Consumer<T> success){
        var busy=new JDialog((Frame)SwingUtilities.getWindowAncestor(this),"CineFlow",true);
        busy.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        busy.add(new JLabel("Выполняется запрос…",SwingConstants.CENTER));
        busy.setSize(260,105); busy.setLocationRelativeTo(this);
        new SwingWorker<T,Void>(){
            protected T doInBackground() throws Exception {return task.call();}
            protected void done(){
                busy.dispose();
                try {success.accept(get());}
                catch(Exception ex){
                    var cause=ex.getCause()==null?ex:ex.getCause();
                    JOptionPane.showMessageDialog(MainFrame.this,cause.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
        busy.setVisible(true);
    }
    private void login(){
        user=null; cards=List.of(); mode=0; section="Все"; search.setText(""); selectedGenre=null;
        var box=panel(new GridLayout(0,1,8,8));
        var name=new JTextField(24);
        var password=new JPasswordField();
        box.add(label("Ваш кинозал",28,Color.WHITE));
        box.add(label("Логин зрителя",14,Color.WHITE)); box.add(name);
        box.add(label("Пароль зрителя • минимум 8 символов",14,Color.WHITE)); box.add(password);
        for(boolean create:new boolean[]{false,true}){
            box.add(button(create?"Зарегистрироваться":"Войти",()->{
                String login=name.getText(); char[] pass=password.getPassword();
                password.setText("");
                runTask(()->controller.login(login,pass,create),u->{user=u; refresh();});
            }));
        }
        var center=new Art(1,"",true,460);
        box.setOpaque(false);
        var loginArea=panel(new GridBagLayout());
        loginArea.setOpaque(false);
        loginArea.setBorder(new EmptyBorder(0,58,0,0));
        loginArea.add(box);
        center.add(loginArea,BorderLayout.WEST);
        status.setText(demo?"Первый зарегистрированный зритель в локальном режиме получает права администратора.":"При первом запуске зарегистрируйте аккаунт зрителя.");
        showPage(center);
    }
    private void profile(){
        JOptionPane.showMessageDialog(this,new Object[]{user.login(),user.admin()?"Администратор":"Зритель",
            "Закладки   "+cards.stream().filter(c->c.state().favorite()).count(),
            "Открыто видео   "+cards.stream().filter(c->c.state().watched()>0).count(),
            "Мои оценки   "+cards.stream().filter(c->c.state().stars()>0).count()},
            "Профиль",JOptionPane.PLAIN_MESSAGE);
    }
    private void refresh(){runTask(controller::cards,items->{cards=items;render();});}
    private void change(Callable<Void> action){runTask(action,v->refresh());}
    private void choose(int newMode,String category){
        mode=newMode;section=category;selectedGenre=null;search.setText("");slide=0;render();
    }
    private JPanel nav(){
        JPanel bar=row();
        for(String s:List.of("Все","Фильмы","Сериалы","Мультфильмы","Аниме","Новинки")){
            var b=link(s,()->choose(0,s));
            b.setForeground(mode==0 && section.equals(s)?LINK:DARK);bar.add(b);
        }
        var genre=new JComboBox<String>();genre.addItem("Все жанры");
        cards.stream().map(c->c.media().genre()).distinct().sorted().forEach(genre::addItem);
        if(selectedGenre!=null) genre.setSelectedItem(selectedGenre);
        if(genre.getSelectedIndex()==0) selectedGenre=null;
        genre.addActionListener(e->{selectedGenre=genre.getSelectedIndex()==0?null:(String)genre.getSelectedItem();render();});
        search.setToolTipText("Поиск по названию");
        bar.add(genre);bar.add(label("   Поиск",12,MUTED));bar.add(search);bar.add(button("Найти",this::render));
        return bar;
    }
    private void render(){
        var page=stack();line(page,nav());
        var list=controller.filter(cards,mode,selectedGenre,search.getText()).stream()
            .filter(c->section.equals("Все")||section.equals("Новинки")||Listing.type(c.media()).equals(section))
            .toList();
        var recent=list.stream().sorted(Comparator.comparingInt((Card c)->c.media().year()).reversed()).toList();
        if(section.equals("Новинки"))list=recent;
        if(mode==0 && section.equals("Все") && selectedGenre==null && search.getText().isBlank() && !list.isEmpty()){
            var available=list;
            spotlight(page,available);
            var curated=list.stream().filter(c->Listing.of(c.media())!=null)
                .sorted(Comparator.comparingInt(c->Listing.of(c.media()).number()*17%29)).toList();
            if(!curated.isEmpty()){
                var rail=panel(new BorderLayout());
                rail.add(heading("На вечер"));
                var arrows=row();
                arrows.add(link("‹  Назад",()->{slide=Math.floorMod(slide-6,curated.size());render();}));
                arrows.add(link("Дальше  ›",()->{slide=(slide+6)%curated.size();render();}));
                rail.add(arrows,BorderLayout.EAST);line(page,rail);
                var strip=panel(new GridLayout(1,6,14,0));
                for(int i=0;i<Math.min(6,curated.size());i++)strip.add(tile(curated.get((i+slide)%curated.size()),149));
                while(strip.getComponentCount()<6)strip.add(new JPanel());
                line(page,strip);
            }
            if(!hideAd)line(page,advert());
            var moods=row();
            moods.add(label("Настроение    ",14,MUTED));
            for(String[] pair:new String[][]{{"Посмеяться","Комедия"},{"В космос","Фантастика"},{"Разгадать тайну","Детектив"},{"Всей семьёй","Семейный"},{"Немного магии","Фэнтези"}})
                if(list.stream().anyMatch(c->c.media().genre().equals(pair[1])))moods.add(link(pair[0],()->pick(pair[1])));
            moods.add(link("Случайный фильм",()->details(available.get(new Random().nextInt(available.size())))));
            line(page,moods);
        }
        line(page,heading(mode==2?"Продолжить просмотр":mode==1?"Мои закладки":section.equals("Все")?"Каталог":section));
        if(list.isEmpty())line(page,label("   Ничего не найдено. Измените фильтры или вернитесь в каталог.",14,MUTED));
        else if(mode==2) history(page,list);
        else {
            var grid=panel(new GridLayout(0,5,15,17));
            for(Card c:list)grid.add(tile(c,181));
            while(grid.getComponentCount()%5!=0)grid.add(new JPanel());
            line(page,grid);
        }
        status.setText((demo?"Локально":"FreeDB")+"    /    В подборке: "+list.size());
        showPage(page);
    }
    private void pick(String s){section="Все";mode=0;search.setText("");selectedGenre=s;render();}
    private void spotlight(JPanel page,List<Card> list){
        var choices=list.stream().filter(c->Listing.of(c.media())!=null &&
                List.of(1,2,19).contains(Listing.of(c.media()).number())).toList();
        if(choices.isEmpty())return;
        feature=Math.floorMod(feature,choices.size());
        var c=choices.get(feature);
        var m=c.media();
        int n=List.of(1,2,19).indexOf(Listing.of(m).number());
        var hero=new Marquee(n,246);
        hero.place(label("ВЫБОР РЕДАКЦИИ    /    "+(feature+1)+" ИЗ "+choices.size(),12,LINK),32,22,360,22);
        hero.place(label(m.title(),n==2?33:42,Color.WHITE),30,49,650,57);
        hero.place(label(m.year()+"    •    "+m.genre()+"    •    "+Listing.of(m).creator(),14,DARK),33,108,500,24);
        String[] hooks={"Сколько времени стоит дорога домой?","За одну планету сражаются целые династии.","Чтобы вернуться домой, нужно вспомнить своё имя."};
        hero.place(label(hooks[n],15,DARK),33,140,590,24);
        hero.place(button("▶   Трейлер",()->play(c,1)),32,185,132,38);
        var more=button("О фильме",()->details(c));more.setBackground(SURFACE);more.setForeground(DARK);
        hero.place(more,174,185,120,38);
        if(choices.size()>1)for(int step:new int[]{-1,1}){
            var b=button(step<0?"‹":"›",()->{feature+=step;render();});
            b.setFont(new Font("Dialog",Font.BOLD,21));b.setBackground(SURFACE);b.setForeground(DARK);
            hero.place(b,step<0?849:896,185,40,38);
        }
        line(page,hero);
    }
    private JPanel advert(){
        var ad=new Marquee(3,86);
        ad.place(label("РЕКЛАМА    /    КИНОХРУСТ",11,Color.WHITE),26,8,355,19);
        ad.place(label("Попкорн на двоих. Или на одну серию.",19,Color.WHITE),26,28,490,27);
        ad.place(label("Солёная карамель    •    Сыр    •    Классика",13,Color.WHITE),26,55,410,21);
        var close=button("×",()->{hideAd=true;render();});
        close.setToolTipText("Скрыть до конца сеанса");close.setFont(new Font("Dialog",Font.BOLD,18));
        close.setBorder(null);close.setForeground(Color.WHITE);close.setBackground(new Color(103,14,24));
        ad.place(close,923,9,30,30);
        return ad;
    }
    private JLabel heading(String s){
        var h=label(s,19,DARK);h.setBorder(new EmptyBorder(15,1,12,10));return h;
    }
    private JPanel tile(Card c,int w){
        var m=c.media();
        var p=panel(new BorderLayout());p.setOpaque(false);
        p.setPreferredSize(new Dimension(w,w*3/2+(w<160?72:83)));
        var b=Posters.cover(m,w,()->details(c));
        b.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(b,BorderLayout.NORTH);
        var caption=stack();caption.setOpaque(false);
        var name=link(m.title(),()->details(c));
        if (w<160 && m.title().length()>17){
            int split=m.title().lastIndexOf(" ",17);
            if(split>0 && m.title().length()-split<=18 && Listing.of(m)!=null && m.title().equals(Listing.of(m).title())){
                name.putClientProperty("html.disable",false);
                name.setText("<html>"+m.title().substring(0,split)+"<br>"+m.title().substring(split+1)+"</html>");
            }
        }
        name.setFont(new Font("Dialog",Font.BOLD,w<160?12:13));
        name.setForeground(DARK);line(caption,name);
        line(caption,label(" "+m.year()+" · "+m.genre(),w<120?10:12,MUTED));
        if(w>160){
            var type=Listing.type(m);
            var tag=label(" "+type+(c.state().favorite()?"   ★":""),12,type.equals("Сериалы")?RED:LINK);
            line(caption,tag);
        }
        p.add(caption);return p;
    }
    private String date(long t){
        return Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm"));
    }
    private void history(JPanel page,List<Card> list){
        var table=panel(new GridLayout(0,3,2,1));table.setBackground(PAPER);
        table.setBorder(new EmptyBorder(8,15,15,15));
        for(String s:List.of("Дата","Название","Последнее видео"))table.add(label(s,15,DARK));
        for(Card c:list){
            table.add(label(date(c.state().watched()),13,DARK));
            table.add(link(c.media().title(),()->details(c)));
            table.add(button(Listing.of(c.media())!=null?"Трейлер":c.media() instanceof Series?"Серия "+c.state().episode():"Смотреть",
                ()->play(c,Math.max(1,Math.min(c.media().sources().size(),c.state().episode())))));
        }
        line(page,table);
    }
    private VideoPanel player;
    private void play(Card c,int ep){
        runTask(()->controller.comments(c.media().id()),messages->{
            showDetails(c,messages);
            var screen=player;
            SwingUtilities.invokeLater(()->startHere(screen,ep));
        });
    }
    private void startHere(VideoPanel screen,int ep){
        if(screen!=player || !screen.isShowing())return;
        var rect=SwingUtilities.convertRectangle(screen,new Rectangle(0,0,screen.getWidth(),screen.getHeight()),scroll.getViewport().getView());
        scroll.getVerticalScrollBar().setValue(rect.y);
        screen.start(ep);
    }
    private void recordOpen(Card c,int ep){
        runTask(()->{
            controller.watched(c,ep);
            return controller.cards();
        },fresh->cards=fresh);
    }
    private Card current(Card c){
        return cards.stream().filter(x->x.media().id()==c.media().id()).findFirst().orElse(c);
    }
    private void details(Card c){
        int id=c.media().id();
        runTask(()->controller.comments(id),messages->showDetails(c,messages));
    }
    private void showDetails(Card c,List<Comment> messages){
        var m=c.media(); var r=Listing.of(m);
        var page=stack();
        line(page,link("‹   Назад к списку",this::render));
        line(page,heading(m.title()));
        var info=panel(new BorderLayout(24,0));
        info.setBorder(new EmptyBorder(2,14,16,14));
        var poster=stack();
        var episodes=new JComboBox<String>();
        for(int i=1;i<=m.sources().size();i++)episodes.addItem("Серия "+i);
        episodes.setSelectedIndex(Math.clamp(c.state().episode()-1,0,m.sources().size()-1));
        player=new VideoPanel(m,episodes.getSelectedIndex()+1,ep->recordOpen(c,ep));
        var screen=player;
        Runnable watch=()->startHere(screen,episodes.getSelectedIndex()+1);
        var picture=Posters.cover(m,196,watch);
        line(poster,picture);
        if(r==null && m instanceof Series)line(poster,episodes);
        line(poster,button(r!=null?"▶  Смотреть трейлер":"▶  Смотреть",watch));
        poster.setPreferredSize(new Dimension(196,poster.getPreferredSize().height));
        info.add(poster,BorderLayout.WEST);
        var text=stack();
        line(text,label(Listing.type(m)+"    •    "+m.year()+"    •    "+m.genre(),16,LINK));
        if(r!=null){
            line(text,label("Страна   "+r.country(),14,DARK));
            line(text,label((m instanceof Series?"Создатель   ":"Режиссёр   ")+r.creator(),14,DARK));
            line(text,heading("О сюжете"));
            line(text,paragraph(r.description(),640));
            var external=row();
            external.add(link("Постер из Википедии",()->runTask(()->kz.cineflow.infrastructure.PosterSource.load(r.wiki()),
                img->JOptionPane.showMessageDialog(this,new JLabel(new ImageIcon(img.getScaledInstance(-1,390,Image.SCALE_SMOOTH))),
                    "Иллюстрация из Wikipedia • "+m.title(),JOptionPane.PLAIN_MESSAGE))));
            external.add(link("Статья  ↗",()->runTask(()->{
                Desktop.getDesktop().browse(java.net.URI.create("https://en.wikipedia.org/wiki/"+r.wiki()));return null;
            },v->{})));
            line(text,external);
        }
        var actions=row();
        actions.add(button(c.state().favorite()?"Убрать из закладок":"+ В закладки",()->updateCard(c,()->{controller.favorite(current(c));return null;})));
        if(user.admin()){
            actions.add(link("Изменить",()->edit(m)));
            actions.add(link("Удалить",()->{
                if(JOptionPane.showConfirmDialog(this,"Удалить карточку вместе с обсуждением?","Удаление",JOptionPane.YES_NO_OPTION)==0)
                    change(()->{controller.delete(c);return null;});
            }));
        }
        line(text,actions);
        var score=new JComboBox<>(new String[]{"Без оценки","1","2","3","4","5"});
        score.setSelectedIndex(c.state().stars());
        var review=new JTextArea(c.state().review(),2,30);review.setLineWrap(true);
        var rating=row();rating.add(label("Личная заметка",13,MUTED));rating.add(score);
        rating.add(new JScrollPane(review));
        rating.add(link("Сохранить",()->{
            int stars=score.getSelectedIndex();String value=review.getText();
            updateCard(c,()->{controller.review(current(c),stars,value);return null;});
        }));
        line(text,rating);
        info.add(text);line(page,info);
        line(page,screen);
        line(page,heading("Обсуждение   ·   "+messages.size()));
        var composer=row();
        composer.add(button("Написать комментарий",()->compose(c,null)));
        composer.add(label("В обсуждении есть примеры отзывов. Скройте развязку под спойлером.",12,MUTED));
        line(page,composer);
        var threads=new HashMap<Integer,List<Comment>>();
        for(Comment msg:messages)threads.computeIfAbsent(msg.parent(),k->new ArrayList<>()).add(msg);
        for(var msg:threads.getOrDefault(0,List.of()).stream().sorted(Comparator.comparingLong(Comment::posted).reversed()).toList())thread(page,c,msg,threads,0);
        status.setText(r==null?"CineFlow    /    Просмотр":"Трейлер YouTube   •   Для полной версии выберите свой файл MP4.");
        showPage(page);
    }
    private void updateCard(Card c,Callable<Void> task){
        runTask(()->{task.call();return controller.cards();},fresh->{
            cards=fresh;
            fresh.stream().filter(k->k.media().id()==c.media().id()).findFirst().ifPresentOrElse(this::details,this::render);
        });
    }
    private void compose(Card c,Comment parent){
        var body=new JTextArea(4,42);var hidden=new JTextArea(4,42);
        for(var t:List.of(body,hidden)){t.setLineWrap(true);t.setWrapStyleWord(true);}
        Object[] fields={"Видно всем",new JScrollPane(body),"Спойлер • откроется по нажатию",new JScrollPane(hidden)};
        while(JOptionPane.showConfirmDialog(this,fields,parent==null?"Комментарий":"Ответ для "+parent.author(),
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==0){
            String a=body.getText(),b=hidden.getText();
            if((a.isBlank()&&b.isBlank())||a.length()>1500||b.length()>1500){
                JOptionPane.showMessageDialog(this,"Введите текст. Лимит каждого поля — 1500 символов.");continue;
            }
            discussionChange(c,()->controller.post(c.media().id(),parent==null?0:parent.id(),a,b));break;
        }
    }
    private void discussionChange(Card card,Runnable task){
        int pos=scroll.getVerticalScrollBar().getValue();
        runTask(()->{task.run();return controller.comments(card.media().id());},list->{
            showDetails(current(card),list);
            SwingUtilities.invokeLater(()->scroll.getVerticalScrollBar().setValue(pos));
        });
    }
    private void thread(JPanel page,Card card,Comment msg,Map<Integer,List<Comment>> threads,int depth){
        var box=stack();
        int indent=Math.min(depth,4)*30;
        box.setBackground(msg.id()%2==0?SURFACE:new Color(22,28,43));
        box.setBorder(BorderFactory.createCompoundBorder(new EmptyBorder(4,indent+12,4,12),
            BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,depth>0?3:0,0,0,RED),new EmptyBorder(7,12,7,12))));
        var author=row();author.setOpaque(false);
        var initial=label(msg.author().replace("@","").substring(0,1).toUpperCase(),14,Color.WHITE);
        initial.setHorizontalAlignment(SwingConstants.CENTER);
        initial.setPreferredSize(new Dimension(29,29));initial.setOpaque(true);
        initial.setBackground(Color.getHSBColor(Math.floorMod(msg.author().hashCode(),360)/360f,.61f,.56f));
        author.add(initial);author.add(label(msg.author(),15,DARK));author.add(label("   "+date(msg.posted()),12,MUTED));
        line(box,author);
        if(!msg.body().isBlank())line(box,paragraph(msg.body(),865-indent));
        var links=row();links.setOpaque(false);
        if(!msg.spoiler().isBlank()){
            var toggle=button("Спойлер  !",()->{});
            toggle.setBackground(RED);
            var secret=paragraph(msg.spoiler(),865-indent);
            secret.setVisible(false);
            toggle.addActionListener(e->{
                boolean reveal=!secret.isVisible();
                secret.setVisible(reveal);
                toggle.setText(reveal?"Скрыть спойлер":"Спойлер  !");
                box.getParent().setMaximumSize(new Dimension(Integer.MAX_VALUE,box.getPreferredSize().height));
                page.setPreferredSize(null);
                page.setPreferredSize(new Dimension(WIDTH_PX,page.getPreferredSize().height));
                page.revalidate();page.repaint();
            });
            links.add(toggle);box.add(secret);
        }
        links.add(link("Ответить",()->compose(card,msg)));
        links.add(link((msg.supported()?"Снять поддержку":"Поддерживаю!")+"  ("+msg.votes()+")",
            ()->discussionChange(card,()->controller.vote(msg))));
        line(box,links);line(page,box);
        for(var reply:threads.getOrDefault(msg.id(),List.of()))thread(page,card,reply,threads,depth+1);
    }
    private void edit(Media m){
        var title=new JTextField(m==null?"":m.title(),34);
        var genreField=new JTextField(m==null?"":m.genre());
        var year=new JTextField(m==null?"2026":String.valueOf(m.year()));
        var series=new JCheckBox("Сериал",m instanceof Series);
        var links=new JTextArea(m==null?"":String.join("\n",m.sources()),5,34);
        Object[] fields={"Название",title,"Жанр",genreField,"Год",year,series,
            "Одна HTTPS-ссылка на строку, в порядке серий","Для примера можно указать media/clip1.mp4",new JScrollPane(links)};
        if(JOptionPane.showConfirmDialog(this,fields,"Карточка",JOptionPane.OK_CANCEL_OPTION)==0){
            String name=title.getText(), g=genreField.getText(), y=year.getText(), src=links.getText();
            boolean show=series.isSelected();
            change(()->{controller.save(m==null?0:m.id(),name,g,y,show,src);return null;});
        }
    }
}
