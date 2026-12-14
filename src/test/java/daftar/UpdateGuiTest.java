package daftar;
import javax.swing.*;
import java.awt.*;
import java.nio.file.*;
import java.util.*;
import static daftar.SwingSmoke.*;

/** Exercises the actual first-run and both transaction forms under a display. */
public class UpdateGuiTest {
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);System.out.println("PASS "+message);}
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("daftari-first-run-");System.setProperty("daftar.dir",root.toString());
        App.main(new String[0]);Window w=window();click(w,"المتابعة بدون رمز");
        App app=null;
        for(int i=0;i<50;i++){Window x=window();if(x instanceof App a){app=a;break;}Thread.sleep(100);}
        final App a=app;check(a!=null,"first-run opens actual dashboard directly");
        check(edt(()->a.ledger.shop().equals("دفتري الأول")&&a.ledger.customers().isEmpty()),"default notebook is empty");
        check(edt(()->a.notebooks.list(a.bookId,a.ledger).size()==1),"only one default notebook created");
        edt(()->{a.ledger.addCustomer("أحمد محمد","07700000011","");a.ledger.addCustomer("علي حسن","07800000022","");a.ledger.addCustomer("أحمد خالد","07900000033","");a.showPage("home");return null;});
        for(String kind:java.util.List.of("تسجيل دين","تسجيل تسديد")){
            click(a,kind);Window dialog=window();
            check(dialog instanceof JDialog,"opened "+kind);
            edt(()->{var parts=walk(dialog);JTextField field=(JTextField)parts.stream().filter(c->c instanceof JTextField f&&"البحث بالاسم أو رقم الهاتف".equals(f.getToolTipText())).findFirst().orElseThrow();JComboBox<?> combo=(JComboBox<?>)parts.stream().filter(c->c instanceof JComboBox<?>).findFirst().orElseThrow();
                yes(combo.getItemCount()==3&&combo.getSelectedItem()==null);field.setText("أحمد");yes(combo.getItemCount()==2&&combo.getSelectedItem()==null);field.setText("00000022");yes(combo.getItemCount()==1&&((App.Choice)combo.getSelectedItem()).id()==2);field.setText("no match");yes(combo.getItemCount()==0&&combo.getSelectedItem()==null);return null;});
            check(true,"search by name and phone; no stale selection in "+kind);click(dialog,"إلغاء");
        }
        edt(()->{a.showPage("settings");return null;});check(edt(()->walk(a).stream().noneMatch(c->c instanceof JButton b&&b.getText().equals("إدارة الدفاتر"))),"duplicate settings card removed");
        click(a,"الدفاتر");Window manager=window();check(edt(()->walk(manager).stream().anyMatch(c->c instanceof JButton b&&b.getText().equals("استيراد من نسخة"))),"import retained in notebook manager");click(manager,"إغلاق");
        System.out.println("GUI UPDATE CHECKS COMPLETED");System.exit(0);
    }
}
