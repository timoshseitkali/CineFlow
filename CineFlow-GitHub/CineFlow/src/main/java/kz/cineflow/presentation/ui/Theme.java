package kz.cineflow.presentation.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public final class Theme {
    static final Color DARK=new Color(244,247,253), LINK=new Color(95,230,204),
        MUTED=new Color(173,184,203), PAPER=new Color(13,17,27), RED=new Color(255,129,132),
        SURFACE=new Color(28,35,51);
    public static void install(){
        for(String key:new String[]{"Panel","OptionPane","Label","CheckBox","Viewport","ScrollPane","ScrollBar"}){
            UIManager.put(key+".background",PAPER);
            UIManager.put(key+".foreground",DARK);
        }
        UIManager.put("OptionPane.messageForeground",DARK);
        for(String key:new String[]{"TextField","PasswordField","TextArea","ComboBox","List"}){
            UIManager.put(key+".background",SURFACE);
            UIManager.put(key+".foreground",DARK);
            UIManager.put(key+".caretForeground",LINK);
            UIManager.put(key+".selectionBackground",LINK);
            UIManager.put(key+".selectionForeground",PAPER);
        }
        for(String key:new String[]{"TextField","PasswordField","TextArea"})
            UIManager.put(key+".border",new EmptyBorder(7,9,7,9));
        UIManager.put("Button.background",LINK);
        UIManager.put("Button.foreground",PAPER);
        UIManager.put("Button.border",new EmptyBorder(8,14,8,14));
        UIManager.put("ScrollBar.thumb",SURFACE);
        UIManager.put("ScrollBar.track",PAPER);
        UIManager.put("Button.gradient",null);
        UIManager.put("Button.select",new Color(123,177,193));
        UIManager.put("OptionPane.okButtonText","ОК");
        UIManager.put("OptionPane.cancelButtonText","Отмена");
        UIManager.put("OptionPane.yesButtonText","Да");
        UIManager.put("OptionPane.noButtonText","Нет");
    }
    static JPanel panel(LayoutManager layout){return new JPanel(layout);}
    static JPanel row(){return panel(new FlowLayout(FlowLayout.LEFT,6,4));}
    static JPanel stack(){
        JPanel p=new JPanel();
        p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        return p;
    }
    static void line(JPanel page,JComponent part){
        JPanel holder=panel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(part);
        holder.setMaximumSize(new Dimension(Integer.MAX_VALUE,part.getPreferredSize().height));
        page.add(holder);
    }
    static JLabel label(String s,int size,Color color){
        var l=new JLabel(s);
        l.putClientProperty("html.disable",true);
        l.setForeground(color);
        l.setFont(new Font("Dialog",size>=15?Font.BOLD:Font.PLAIN,size));
        return l;
    }
    static JButton button(String s,Runnable action){
        var b=new JButton(s);
        b.putClientProperty("html.disable",true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(LINK); b.setForeground(PAPER); b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8,11,8,11));
        b.addMouseListener(new java.awt.event.MouseAdapter(){
            Color before;
            public void mouseEntered(java.awt.event.MouseEvent e){
                original=b.getBorder();before=b.getForeground();
                if(!b.isContentAreaFilled())b.setForeground(before.equals(LINK)?Color.WHITE:LINK);
                else if(b.getIcon()!=null)b.setBorder(BorderFactory.createLineBorder(LINK,2));
            }
            public void mouseExited(java.awt.event.MouseEvent e){
                if(before!=null)b.setForeground(before);
                if(original!=null||b.getIcon()!=null)b.setBorder(original);
            }
            javax.swing.border.Border original;

        });
        b.addActionListener(e->action.run());
        return b;
    }
    static JButton link(String s,Runnable action){
        var b=button(s,action);
        b.setForeground(LINK);
        b.setContentAreaFilled(false);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(5,4,5,4));
        b.setToolTipText(s);
        return b;
    }
    static JTextArea paragraph(String text,int width){
        var a=new JTextArea(text);
        a.setLineWrap(true); a.setWrapStyleWord(true); a.setEditable(false);
        a.setOpaque(false);a.setForeground(DARK);
        a.setFont(new Font("Dialog",Font.PLAIN,14));
        a.setSize(width,Short.MAX_VALUE);
        a.setPreferredSize(new Dimension(width,a.getPreferredSize().height+6));
        return a;
    }
}
