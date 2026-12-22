package kz.cineflow;

import javax.swing.*;
import java.awt.GridLayout;
import kz.cineflow.infrastructure.datasource.DatabaseSetup;
import kz.cineflow.infrastructure.datasource.DBconnection;
import kz.cineflow.infrastructure.repository.*;
import kz.cineflow.infrastructure.Pbkdf2;
import kz.cineflow.application.usecase.CinemaService;
import kz.cineflow.presentation.controller.CinemaController;
import kz.cineflow.presentation.ui.MainFrame;

public class Main {
    public static void main(String[] args){
        SwingUtilities.invokeLater(Main::start);
    }
    private static void start(){
        kz.cineflow.presentation.ui.Theme.install();
        var p=DBconnection.defaults();
        var db=new JTextField(p.getProperty("database"),24);
        var user=new JTextField(p.getProperty("user"));
        var pass=new JPasswordField(System.getenv().getOrDefault("CINEFLOW_DB_PASSWORD",""));
        var form=new JPanel(new GridLayout(0,1,4,4));
        form.add(new JLabel("FreeDB   /   "+p.getProperty("host")+" : "+p.getProperty("port")));
        form.add(new JLabel("Имя базы данных")); form.add(db);
        form.add(new JLabel("Пользователь MySQL")); form.add(user);
        form.add(new JLabel("Пароль MySQL")); form.add(pass);
        form.add(new JLabel("FreeDB создаст таблицы и загрузит стартовый каталог один раз."));
        form.add(new JLabel("Локальный режим работает без пароля MySQL и без сохранения на диск."));
        while(true){
            int mode=JOptionPane.showOptionDialog(null,form,"CineFlow   /   Подключение",
                JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,new String[]{"FreeDB","Локально","Выход"},"FreeDB");
            if(mode<0 || mode==2) return;
            if(mode==1){
                var repo=new DemoRepository();
                new MainFrame(new CinemaController(new CinemaService(repo,repo,new Pbkdf2())),true).open();
                return;
            }
            DBconnection.configure(db.getText().strip(),user.getText().strip(),new String(pass.getPassword()));
            var dialog=new JDialog((java.awt.Frame)null,"CineFlow",true);
            dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
            dialog.add(new JLabel("Подключение и подготовка каталога…",SwingConstants.CENTER));
            dialog.setSize(380,110);
            dialog.setLocationRelativeTo(null);
            var setup=new SwingWorker<Void,Void>(){
                protected Void doInBackground() throws Exception{
                    try(var c=DBconnection.getConnection()){DatabaseSetup.initialize(c);}
                    return null;
                }
                protected void done(){dialog.dispose();}
            };
            setup.execute();
            dialog.setVisible(true);
            try {
                setup.get();
                pass.setText("");
                var repo=new JdbcRepository();
                new MainFrame(new CinemaController(new CinemaService(repo,repo,new Pbkdf2())),false).open();
                return;
            } catch(Exception ex){
                Throwable cause=ex;
                while(cause.getCause()!=null)cause=cause.getCause();
                JOptionPane.showMessageDialog(null,new Object[]{"Подключение или настройка не завершены.",
                    cause.getMessage()},
                    "FreeDB",JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
