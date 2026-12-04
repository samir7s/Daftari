package daftar;
import javax.swing.*;
import java.awt.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;

/** GUI smoke test; requires a desktop or Xvfb. Screenshots use synthetic data. */
public class SwingSmoke {
    static <T> T edt(Callable<T> c)throws Exception{FutureTask<T> f=new FutureTask<>(c);SwingUtilities.invokeAndWait(f);return f.get();}
    static java.util.List<Component> walk(Component c){var out=new ArrayList<Component>();out.add(c);if(c instanceof Container p)for(Component x:p.getComponents())out.addAll(walk(x));return out;}
    static Window window()throws Exception{for(int i=0;i<50;i++){Window w=edt(()->Arrays.stream(Window.getWindows()).filter(Window::isShowing).reduce((a,b)->b).orElse(null));if(w!=null)return w;Thread.sleep(100);}throw new AssertionError("window not visible");}
    static void click(Window w,String text)throws Exception{edt(()->{JButton b=(JButton)walk(w).stream().filter(c->c instanceof JButton z&&z.getText().equals(text)&&z.isShowing()).findFirst().orElseThrow();SwingUtilities.invokeLater(b::doClick);return null;});Thread.sleep(250);}
    static void input(Window w,String... values)throws Exception{edt(()->{var fields=walk(w).stream().filter(c->c instanceof JPasswordField&&c.isShowing()).toList();if(fields.size()!=values.length)throw new AssertionError("fields "+fields.size());for(int i=0;i<values.length;i++)((JPasswordField)fields.get(i)).setText(values[i]);return null;});}
    static void shot(Window w,Path p)throws Exception{Thread.sleep(350);Rectangle r=edt(w::getBounds);ImageIO.write(new Robot().createScreenCapture(r),"png",p.toFile());}
    static void yes(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args)throws Exception{Path output=Path.of(args[0]);Files.createDirectories(output);Path root=Files.createTempDirectory("daftari-gui-");PinStore pin=new PinStore(root);Notebooks books=new Notebooks(root);edt(()->{App.theme();return null;});
        FutureTask<Boolean> welcome=new FutureTask<>(()->AccessScreen.enter(null,pin));SwingUtilities.invokeLater(welcome);Window w=window();shot(w,output.resolve("01-welcome.png"));click(w,"إنشاء رمز حماية");shot(w,output.resolve("02-create-pin.png"));input(w,"123456","123456");click(w,"إنشاء الرمز والمتابعة");yes(welcome.get(5,TimeUnit.SECONDS));yes(pin.enabled());System.out.println("GUI PASS welcome -> create PIN");
        FutureTask<Boolean> login=new FutureTask<>(()->AccessScreen.enter(null,pin));SwingUtilities.invokeLater(login);w=window();shot(w,output.resolve("03-login.png"));input(w,"123456");click(w,"دخول");yes(login.get(5,TimeUnit.SECONDS));System.out.println("GUI PASS login");
        var a=books.create("ديون السوق");var b=books.create("دفتر شخصي");try(Ledger l=books.open(a.id())){App.seed(l);l.setShop(a.name());}try(Ledger l=books.open(b.id())){l.addCustomer("زبون شخصي","","");}
        App app=edt(()->{App z=new App(books.open(a.id()),books,a.id(),pin,true);z.setVisible(true);return z;});shot(app,output.resolve("04-home.png"));click(app,"بحث عن زبون");edt(()->{yes(app.page.equals("customers"));app.customerSearch.setText("أحمد");return null;});shot(app,output.resolve("05-search.png"));yes(edt(()->walk(app).stream().anyMatch(c->c instanceof JTable t&&t.getRowCount()==1)));System.out.println("GUI PASS main search button filters customers");
        edt(()->{JComboBox<?> combo=(JComboBox<?>)walk(app).stream().filter(c->c instanceof JComboBox<?>).findFirst().orElseThrow();for(int i=0;i<combo.getItemCount();i++)if(combo.getItemAt(i) instanceof Notebooks.Book bk&&bk.id().equals(b.id())){combo.setSelectedIndex(i);break;}return null;});yes(edt(()->app.bookId.equals(b.id())&&app.ledger.customers().size()==1));shot(app,output.resolve("06-other-notebook.png"));System.out.println("GUI PASS switch notebook through combo");
        edt(()->{app.showPage("settings");return null;});shot(app,output.resolve("07-settings.png"));edt(()->{app.ledger.close();app.dispose();return null;});System.out.println("GUI TOTAL PASS 4/4");System.exit(0);
    }
}
