package daftar;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.Arrays;
import static daftar.App.*;

/** Arabic welcome / PIN creation / login dialogs using the same design system. */
final class AccessScreen {
    private final JDialog window;
    private final JPanel body;
    private boolean accepted;
    private final PinStore pin;
    private AccessScreen(Component owner,PinStore pin){this.pin=pin;window=new JDialog(owner==null?null:SwingUtilities.getWindowAncestor(owner),"دفتري | DAFTARI",Dialog.ModalityType.APPLICATION_MODAL);AppIcon.apply(window);window.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);JPanel outer=new JPanel(new GridBagLayout());outer.setBackground(new Color(240,245,244));body=card(new GridBagLayout());body.setPreferredSize(new Dimension(390,490));outer.add(body);window.setContentPane(outer);window.setSize(800,600);window.setMinimumSize(new Dimension(450,550));window.setLocationRelativeTo(owner);}
    private void add(Component c,int y){GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=y;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(5,14,5,14);body.add(c,g);}
    private JLabel centered(String t,int size,boolean bold,Color color){JLabel l=label(t,size,bold,color);l.setHorizontalAlignment(SwingConstants.CENTER);return l;}
    private void base(String title,String subtitle){body.removeAll();window.getRootPane().setDefaultButton(null);add(centered("دفتري",36,true,NAVY),0);add(centered("نظام إدارة ديون الزبائن",14,false,MUTED),1);add(new JSeparator(),2);add(centered(title,23,true,INK),3);add(centered(subtitle,13,false,MUTED),4);}
    private JButton action(String text,boolean primary,Runnable r){JButton b=button(text,primary?TEAL:new Color(229,238,241),primary?WHITE:INK);b.addActionListener(e->r.run());return b;}
    private void finish(){accepted=true;window.dispose();}
    private void error(Exception e){JOptionPane.showMessageDialog(window,e.getMessage(),"تنبيه",JOptionPane.ERROR_MESSAGE);}
    private void refresh(){body.revalidate();body.repaint();}
    void welcome(){base("مرحباً بك في دفتري","اختر طريقة الوصول إلى دفاترك");add(action("إنشاء رمز حماية",true,this::create),6);add(action("المتابعة بدون رمز",false,()->{try{pin.disable(new char[0]);finish();}catch(Exception e){error(e);}}),7);add(centered("يمكن تغيير اختيارك لاحقاً من الإعدادات",12,false,MUTED),9);refresh();}
    private JPasswordField field(){JPasswordField f=new JPasswordField(16);f.setFont(FONT.deriveFont(20f));f.setHorizontalAlignment(SwingConstants.CENTER);f.setBorder(new CompoundBorder(new LineBorder(BORDER),new EmptyBorder(7,8,7,8)));return f;}
    private void create(){base("إنشاء رمز الحماية","من 4 إلى 8 أرقام لجميع الدفاتر");JPasswordField a=field(),b=field();add(label("رمز الحماية",14,true,INK),5);add(a,6);add(label("تأكيد الرمز",14,true,INK),7);add(b,8);JCheckBox show=new JCheckBox("إظهار الرمز");show.setOpaque(false);show.setComponentOrientation(RTL);char echo=a.getEchoChar();show.addActionListener(e->{a.setEchoChar(show.isSelected()?(char)0:echo);b.setEchoChar(show.isSelected()?(char)0:echo);});add(show,9);JButton save=action("إنشاء الرمز والمتابعة",true,()->{char[] x=a.getPassword(),y=b.getPassword();try{pin.change(new char[0],x,y);finish();}catch(Exception e){error(e);}finally{Arrays.fill(x,'\0');Arrays.fill(y,'\0');}});add(save,10);add(action("رجوع",false,this::welcome),11);window.getRootPane().setDefaultButton(save);refresh();}
    private void login(){base("أهلاً بعودتك","أدخل رمز الحماية لفتح جميع الدفاتر");JPasswordField f=field();add(f,6);JLabel status=centered(" ",13,false,RED);add(status,7);JButton enter=button("دخول",TEAL,WHITE);enter.addActionListener(e->{char[] x=f.getPassword();try{if(pin.verify(x)){finish();return;}status.setText("الرمز غير صحيح، حاول مجدداً");f.setText("");enter.setEnabled(false);Timer timer=new Timer(1200,t->{enter.setEnabled(true);f.requestFocusInWindow();});timer.setRepeats(false);timer.start();}catch(Exception ex){error(ex);}finally{Arrays.fill(x,'\0');}});add(enter,8);add(action("خروج",false,window::dispose),9);window.getRootPane().setDefaultButton(enter);refresh();}
    static boolean enter(Component owner,PinStore pin)throws Exception{if(pin.configured()&&!pin.enabled())return true;AccessScreen s=new AccessScreen(owner,pin);if(pin.configured())s.login();else s.welcome();s.window.setVisible(true);return s.accepted;}
}
