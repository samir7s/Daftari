package daftar;
import static daftar.Model.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Regression checks for the four date ranges and FIFO allocation. */
public class DueRangeTest {
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);System.out.println("PASS "+message);}
    static Set<Long> ids(List<Ledger.Due> rows){Set<Long> ids=new HashSet<>();for(var r:rows)ids.add(r.entryId());return ids;}
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("daftari-due-regression-");LocalDate today=LocalDate.now(),old=today.minusDays(10);
        try(Ledger l=new Ledger(Store.open(root))){
            long c=l.addCustomer("أحمد محمد","07700000101","");
            long noDate=l.addEntry(c,Kind.DEBT,100,old,null,"");
            long late=l.addEntry(c,Kind.DEBT,200,old.plusDays(1),today.minusDays(1),"");
            long now=l.addEntry(c,Kind.DEBT,300,old.plusDays(2),today,"");
            long week=l.addEntry(c,Kind.DEBT,400,old.plusDays(3),today.plusDays(7),"");
            long next=l.addEntry(c,Kind.DEBT,500,old.plusDays(4),today.plusDays(8),"");
            long month=l.addEntry(c,Kind.DEBT,600,old.plusDays(5),today.plusDays(30),"");
            long far=l.addEntry(c,Kind.DEBT,700,old.plusDays(6),today.plusDays(31),"");
            long paid=l.addEntry(c,Kind.PAYMENT,150,today,null,"");
            check(ids(l.dueForRange(today,0)).equals(Set.of(late)),"overdue excludes today and future");
            check(l.dueForRange(today,0).get(0).remaining()==150,"FIFO consumes undated older debt before dated debt");
            check(ids(l.dueForRange(today,1)).equals(Set.of(late,now)),"through today includes overdue and today");
            check(ids(l.dueForRange(today,2)).equals(Set.of(now,week)),"next seven days excludes overdue and includes boundaries");
            check(ids(l.dueForRange(today,3)).equals(Set.of(now,week,next,month)),"next thirty days excludes overdue and day 31");
            l.addEntry(c,Kind.PAYMENT,150,today,null,"");
            check(l.dueForRange(today,0).isEmpty(),"fully settled debt disappears");
            l.reverse(paid,"test correction");
            check(l.dueForRange(today,0).get(0).remaining()==150,"reversing payment restores outstanding debt");
            l.reverse(far,"test debt correction");
            check(!ids(l.due(today.plusDays(40))).contains(far),"reversed debt disappears");
            check(l.due(today.plusDays(40)).stream().mapToLong(Ledger.Due::remaining).sum()==l.balance(c),"dated remaining total reconciles after undated debt fully settled");
        }
    }
}
