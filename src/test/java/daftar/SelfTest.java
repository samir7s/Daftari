package daftar;
import static daftar.Model.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Standalone acceptance checks. Run scripts/test.bat or build.sh. */
public class SelfTest {
    static int passed=0;interface Task {void run()throws Exception;}
    static void eq(long a,long b){if(a!=b)throw new AssertionError(a+" != "+b);}
    static void yes(boolean b){if(!b)throw new AssertionError("expected true");}
    static void rejects(Task t)throws Exception{try{t.run();}catch(Exception e){return;}throw new AssertionError("Expected rejection");}
    static void test(String id,Task t)throws Exception{t.run();passed++;System.out.println("PASS "+id);}
    static char[] pass(){return "test12345".toCharArray();}
    public static void main(String[] args)throws Exception{Path dir=Files.createTempDirectory("daftar-tests-");boolean sqlite=Arrays.asList(args).contains("--sqlite");boolean hsql=Arrays.asList(args).contains("--hsql");Path file=dir.resolve("data");Store store=sqlite?new SqliteStore(dir.resolve("test.sqlite")):hsql?new HsqlStore(dir.resolve("test-db")):new FileStore(file);LocalDate n=LocalDate.now();Ledger l=new Ledger(store);long[] cid={0},entry={0};
        test("T01 add customer",()->{cid[0]=l.addCustomer("أحمد محمد","07700000000","");eq(l.customers().size(),1);});
        test("T02 empty name",()->{rejects(()->l.addCustomer(" ","",""));eq(l.customers().size(),1);});
        test("T03 debt 50000",()->{entry[0]=l.addEntry(cid[0],Kind.DEBT,50000,n,n,"first");eq(l.balance(cid[0]),50000);});
        test("T04 payment 20000",()->{l.addEntry(cid[0],Kind.PAYMENT,20000,n,null,"payment");eq(l.balance(cid[0]),30000);});
        test("T05 reject 40000 payment",()->{rejects(()->l.addEntry(cid[0],Kind.PAYMENT,40000,n,null,""));eq(l.balance(cid[0]),30000);eq(l.entries().size(),2);});
        test("T06 invalid amounts",()->{for(String x:List.of("-50","abc","0","1.5",""))rejects(()->Ledger.amount(x));eq(Ledger.amount("٥٠٬٠٠٠"),50000);rejects(()->l.addEntry(cid[0],Kind.DEBT,-100,n,null,""));eq(l.entries().size(),2);});
        test("T07 reopen persisted data",()->{try(Ledger reopened=new Ledger(sqlite?new SqliteStore(dir.resolve("test.sqlite")):hsql?new HsqlStore(dir.resolve("test-db")):new FileStore(file))){eq(reopened.balance(cid[0]),30000);eq(reopened.entries().size(),2);}});
        test("T08 search",()->{eq(l.search("أحمد",false).size(),1);eq(l.search("0770",false).size(),1);eq(l.search("zzz",false).size(),0);});
        test("T09 correction retained and duplicate rejected",()->{long correction=l.addEntry(cid[0],Kind.DEBT,10000,n,null,"mistake");l.reverse(correction,"wrong amount");eq(l.balance(cid[0]),30000);eq(l.entries().size(),4);rejects(()->l.reverse(correction,"again"));rejects(()->l.reverse(entry[0],"would be negative"));});
        test("FR08 password setup and change",()->{l.setPassword(new char[0],pass());yes(l.authenticate(pass()));yes(!l.authenticate("wrong".toCharArray()));rejects(()->l.setPassword("wrong".toCharArray(),"new12345".toCharArray()));l.setPassword(pass(),"new12345".toCharArray());yes(l.authenticate("new12345".toCharArray()));});
        Path backup=dir.resolve("copy.backup"),safety=dir.resolve("safety.backup");
        test("T10 restore valid backup and safety copy",()->{l.backup(backup);l.addEntry(cid[0],Kind.DEBT,7000,n,null,"new");eq(l.balance(cid[0]),37000);l.restore(backup,safety);eq(l.balance(cid[0]),30000);eq(Snapshot.read(safety).entries.size(),5);});
        test("T11 corrupted backup rejected",()->{Path bad=dir.resolve("bad.backup");byte[] bytes=Files.readAllBytes(backup);bytes[20]^=42;Files.write(bad,bytes);rejects(()->l.restore(bad,dir.resolve("unused.backup")));eq(l.balance(cid[0]),30000);yes(!Files.exists(dir.resolve("unused.backup")));});
        test("FR06 totals reconcile",()->{var t=l.totals(n,n);eq(t.debts(),60000);eq(t.payments(),20000);eq(t.correction(),-10000);eq(t.net(),30000);eq(l.total(),30000);});
        test("due dates FIFO and reversal",()->{var d=l.due(n);eq(d.size(),1);eq(d.get(0).remaining(),30000);});
        test("FR09 archive only settled account",()->{rejects(()->l.archive(cid[0],true));l.addEntry(cid[0],Kind.PAYMENT,30000,n,null,"full");l.archive(cid[0],true);eq(l.search("أحمد",false).size(),0);eq(l.search("أحمد",true).size(),1);rejects(()->l.addEntry(cid[0],Kind.DEBT,1,n,null,""));l.archive(cid[0],false);eq(l.search("أحمد",false).size(),1);eq(l.due(n).size(),0);});
        test("edit customer and shop",()->{l.editCustomer(cid[0],"أحمد علي","123","note");yes(l.customer(cid[0]).name().equals("أحمد علي"));l.setShop("متجر الاختبار");yes(l.shop().equals("متجر الاختبار"));});
        test("backdated payment cannot create negative historical balance",()->{l.addEntry(cid[0],Kind.DEBT,500,n,null,"");rejects(()->l.addEntry(cid[0],Kind.PAYMENT,1,n.minusDays(1),null,""));eq(l.balance(cid[0]),500);});
        test("atomic commit on simulated save failure",()->{Store failing=new Store(){public State load(){return new State();}public void save(State x)throws Exception{throw new java.io.IOException("simulated");}public String label(){return "test";}};try(Ledger x=new Ledger(failing)){rejects(()->x.addCustomer("test","",""));eq(x.customers().size(),0);}});
        test("NFR05 search 1000 customers",()->{State fixture=new State();for(int i=1;i<=1000;i++)fixture.customers.add(new Customer(i,"Customer "+i,"","",false));Path p=dir.resolve("fixture");Store bench=hsql?new HsqlStore(dir.resolve("bench-db")):new FileStore(p);bench.save(fixture);try(Ledger x=new Ledger(bench)){long start=System.nanoTime();eq(x.search("Customer 1000",false).size(),1);long ms=(System.nanoTime()-start)/1_000_000;System.out.println("  search ms: "+ms);yes(ms<2000);}});
        l.close();
        if(hsql){
            test("DB20 closed database reopen via Store.open",()->{Path fresh=dir.resolve("new-install");long id;try(Ledger a=new Ledger(Store.open(fresh))){yes(a.storage().contains("HSQLDB"));id=a.addCustomer("زبون اختبار","0771","");a.addEntry(id,Kind.DEBT,70000,n,null,"");a.addEntry(id,Kind.PAYMENT,15000,n,null,"");}try(Ledger a=new Ledger(Store.open(fresh))){eq(a.balance(id),55000);eq(a.entries().size(),2);yes(a.customer(id).name().equals("زبون اختبار"));}});
            test("DB21 migrate original snapshot to relational storage",()->{Path fresh=dir.resolve("migration");try(Ledger a=new Ledger(Store.open(fresh))){a.restore(backup,dir.resolve("migration-safety.backup"));eq(a.balance(cid[0]),30000);yes(a.authenticate("new12345".toCharArray()));}});
            test("DB22 database foreign key rejects orphan",()->{Path db=dir.resolve("direct-db");try(HsqlStore st=new HsqlStore(db);java.sql.Connection c=java.sql.DriverManager.getConnection("jdbc:hsqldb:file:"+db.toAbsolutePath()+";shutdown=true","SA","");java.sql.Statement q=c.createStatement()){try{q.executeUpdate("INSERT INTO ledger_entries VALUES(1,999,'DEBT',100,'2026-12-01',NULL,'',NULL)");throw new AssertionError("orphan accepted");}catch(java.sql.SQLException expected){} } });
        }
        System.out.println("TOTAL PASS "+passed+" / "+passed+" | backend: "+(sqlite?"SQLite":hsql?"HSQLDB":"atomic file"));
    }
}
