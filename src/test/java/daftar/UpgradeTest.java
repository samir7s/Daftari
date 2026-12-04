package daftar;
import java.nio.file.*;
import java.time.*;
import static daftar.Model.*;
import static daftar.SelfTest.*;
public class UpgradeTest {
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("daftari-v3-test-");
        PinStore pin=new PinStore(root);Notebooks books=new Notebooks(root);
        test("V3-01 first-run protection choice",()->{yes(!pin.configured());pin.disable(new char[0]);yes(new PinStore(root).configured());yes(!new PinStore(root).enabled());});
        test("V3-02 optional PIN activation and validation",()->{rejects(()->pin.change(new char[0],"12".toCharArray(),"12".toCharArray()));rejects(()->pin.change(new char[0],"1234".toCharArray(),"4321".toCharArray()));rejects(()->pin.change(new char[0],"abcd".toCharArray(),"abcd".toCharArray()));pin.change(new char[0],"1234".toCharArray(),"١٢٣٤".toCharArray());yes(new PinStore(root).verify("1234".toCharArray()));yes(!pin.verify("5678".toCharArray()));});
        test("V3-03 PIN change requires current PIN",()->{rejects(()->pin.change("wrong".toCharArray(),"5678".toCharArray(),"5678".toCharArray()));pin.change("1234".toCharArray(),"5678".toCharArray(),"5678".toCharArray());yes(!new PinStore(root).verify("1234".toCharArray()));yes(new PinStore(root).verify("5678".toCharArray()));});
        test("V3-04 disable requires PIN and persists",()->{rejects(()->pin.disable("1234".toCharArray()));pin.disable("5678".toCharArray());yes(!new PinStore(root).enabled());});
        var a=books.create("السوق");var b=books.create("شخصي");
        test("V3-05 create and list independent notebooks",()->{eq(books.list(null,null).size(),2);rejects(()->books.create(" "));yes(!a.id().equals(b.id()));});
        long ca,cb;LocalDate n=LocalDate.now();try(Ledger x=books.open(a.id());Ledger y=books.open(b.id())){
            ca=x.addCustomer("أحمد","0771","");cb=y.addCustomer("أحمد","0781","");x.addEntry(ca,Kind.DEBT,50000,n,null,"");y.addEntry(cb,Kind.DEBT,10000,n,null,"");
            test("V3-06 same names and IDs isolated",()->{eq(ca,cb);eq(x.total(),50000);eq(y.total(),10000);eq(x.search("0771",false).size(),1);eq(y.search("0771",false).size(),0);});
            test("V3-07 customer deletion protects outstanding debts",()->{rejects(()->x.deleteCustomer(ca));eq(x.total(),50000);eq(x.customers().size(),1);});
            test("V3-08 empty account is actually deleted",()->{long empty=x.addCustomer("حساب فارغ","","");yes(x.deleteCustomer(empty));eq(x.customers().size(),1);});
            test("V3-09 settled account with history archived",()->{x.addEntry(ca,Kind.PAYMENT,50000,n,null,"");yes(!x.deleteCustomer(ca));eq(x.entries().size(),2);eq(x.search("أحمد",false).size(),0);eq(x.search("أحمد",true).size(),1);});
            test("V3-10 notebook rename and backup scope",()->{x.setShop("السوق الجديد");Path backup=root.resolve("book.backup");x.backup(backup);yes(books.list(a.id(),x).stream().anyMatch(t->t.name().equals("السوق الجديد")));y.restoreNotebook(backup,root.resolve("safety.backup"));yes(y.shop().equals("شخصي"));eq(y.total(),0);yes(!pin.enabled());});
        }
        test("V3-11 reopening retains notebook data",()->{try(Ledger x=books.open(a.id())){yes(x.shop().equals("السوق الجديد"));eq(x.entries().size(),2);yes(x.customer(ca).archived());}});
        test("V3-12 delete notebook moves it to recovery",()->{Path removed=books.remove(a.id());yes(Files.isDirectory(removed));eq(books.list(null,null).size(),1);rejects(()->books.open(a.id()));try(Ledger y=books.open(b.id())){eq(y.entries().size(),2);}});
        test("V3-13 import backup creates a separate notebook",()->{var c=books.importBackup("نسخة مستوردة",root.resolve("book.backup"));try(Ledger x=books.open(c.id())){eq(x.entries().size(),2);yes(x.shop().equals("نسخة مستوردة"));}eq(books.list(null,null).size(),2);});
        System.out.println("TOTAL V3 PASS "+passed+" / "+passed);
    }
}
