import kz.cineflow.infrastructure.datasource.DBconnection;
import javax.swing.*;

public class CheckFreeDB {
    public static void main(String[] args) throws Exception {
        var p=DBconnection.defaults();
        var name=new JTextField(p.getProperty("database"));
        var user=new JTextField(p.getProperty("user"));
        var password=new JPasswordField(System.getenv().getOrDefault("CINEFLOW_DB_PASSWORD",""));
        if(JOptionPane.showConfirmDialog(null,new Object[]{"База",name,"Пользователь",user,"Пароль",password},
                "Проверка FreeDB",JOptionPane.OK_CANCEL_OPTION)!=0) return;
        DBconnection.configure(name.getText().strip(),user.getText().strip(),new String(password.getPassword()));
        try(var c=DBconnection.getConnection();var s=c.createStatement()){
            try(var tls=s.executeQuery("SHOW SESSION STATUS LIKE 'Ssl_cipher'")){
                if (!tls.next() || tls.getString(2).isBlank()) throw new java.sql.SQLException("TLS не активен");
                System.out.println("TLS: " + tls.getString(2));
            }
            for(String table:new String[]{"cf_users","cf_titles","cf_episodes","cf_activity","cf_comments","cf_votes"}){
                try(var rows=s.executeQuery("SELECT COUNT(*) FROM "+table)){
                    rows.next();
                    System.out.println(table+" = "+rows.getInt(1));
                }
            }
            System.out.println("FreeDB OK");
        }
    }
}
