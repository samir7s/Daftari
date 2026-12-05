package daftar;
import javax.swing.*; import java.awt.*; import java.nio.file.*; import java.util.*;
public class TestFlow {
 static int stage=0, ticks=0; static Path root; static boolean existing, withPin;
 static <T extends Component> java.util.List<T> find(Component c,Class<T> type){var out=new ArrayList<T>();if(type.isInstance(c))out.add(type.cast(c)); if(c instanceof Container p)for(Component child:p.getComponents())out.addAll(find(child,type));return out;}
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 static long count() throws Exception {try(var s=Files.list(root.resolve("notebooks"))){return s.filter(Files::isDirectory).count();}}
 public static void main(String[] args)throws Exception{
 root=Files.createTempDirectory("daftari-test-"); existing=args.length>0 && args[0].equals("existing"); withPin=args.length>0 && args[0].equals("pin"); System.setProperty("daftar.dir",root.toString());
 if(existing){new PinStore(root).disable(new char[0]);new Notebooks(root).create("دفتر قديم");}
 new javax.swing.Timer(300,e->{try{if(++ticks>100)throw new AssertionError("timeout stage="+stage);for(Window w:Window.getWindows()){
 if(!w.isShowing())continue;
 var bs=find(w,JButton.class);
 if(stage==0&&!existing&&w instanceof JDialog){System.out.println("welcome buttons: "+bs.stream().map(JButton::getText).toList()); var b=bs.stream().filter(x->withPin?!x.getText().contains("بدون"):x.getText().contains("بدون")).findFirst().orElseThrow();stage=withPin?10:1;SwingUtilities.invokeLater(b::doClick);return;}
 if(stage==10&&w instanceof JDialog d){var fs=find(w,JPasswordField.class);if(fs.size()!=2)continue;for(var f:fs)f.setText("1234");stage=1;SwingUtilities.invokeLater(d.getRootPane().getDefaultButton()::doClick);return;}
 if(stage==1&&w instanceof EmptyHome){if(withPin)check(new PinStore(root).verify("1234".toCharArray()),"PIN was not saved");check(count()==0,"book created prematurely");stage=2;bs.stream().filter(b->b.getText().contains("إنشاء دفتر")).findFirst().ifPresent(b->SwingUtilities.invokeLater(b::doClick));return;}
 if(stage==2&&w instanceof JDialog){System.out.println("name buttons: "+bs.stream().map(JButton::getText).toList());stage=3;bs.stream().filter(b->b.getText().contains("إلغاء")).findFirst().ifPresent(b->SwingUtilities.invokeLater(b::doClick));return;}
 if(stage==3&&w instanceof EmptyHome){check(count()==0,"cancel created book");stage=4;bs.stream().filter(b->b.getText().contains("إنشاء دفتر")).findFirst().ifPresent(b->SwingUtilities.invokeLater(b::doClick));return;}
 if(stage==4&&w instanceof JDialog){find(w,JTextField.class).get(0).setText("دفتر الاختبار");stage=5;bs.stream().filter(b->b.getText().equals("حفظ")).findFirst().ifPresent(b->SwingUtilities.invokeLater(b::doClick));return;}
 if((stage==5||existing)&&w instanceof App a){check(count()==1,"wrong number of books");check(a.ledger.shop().equals(existing?"دفتر قديم":"دفتر الاختبار"),"wrong notebook name");check(!a.ledger.customers().iterator().hasNext(),"unexpected customers");System.out.println("PASS: "+(existing?"existing book opens directly":"welcome -> empty home -> cancel -> create -> main app"));System.exit(0);}
 }}catch(Throwable ex){ex.printStackTrace();System.exit(1);}}).start(); App.main(new String[0]); }
}
