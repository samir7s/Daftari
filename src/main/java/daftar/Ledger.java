package daftar;
import static daftar.Model.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Business rules; no Swing dependency. A mutation is saved before it becomes visible. */
public final class Ledger implements AutoCloseable {
    private final Store store;
    private State state;
    public static final long MAX_AMOUNT=1_000_000_000_000L;
    public Ledger(Store store)throws Exception{this.store=store;state=store.load();validate(state);}
    public String storage(){return store.label();}
    public List<Customer> customers(){return List.copyOf(state.customers);}
    public List<Entry> entries(){return List.copyOf(state.entries);}
    public Customer customer(long id){return state.customers.stream().filter(c->c.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("الزبون غير موجود"));}
    private static String text(String x,int max,boolean required){x=x==null?"":x.strip();if((required&&x.isBlank())||x.length()>max)throw new IllegalArgumentException("تحقق من الحقول المطلوبة وطول النص");return x;}
    private void commit(State s)throws Exception{validate(s);store.save(s);state=s;}
    public long addCustomer(String name,String phone,String notes)throws Exception {State s=state.copy();long id=s.customers.stream().mapToLong(Customer::id).max().orElse(0)+1;s.customers.add(new Customer(id,text(name,120,true),text(phone,60,false),text(notes,1000,false),false));commit(s);return id;}
    public void editCustomer(long id,String name,String phone,String notes)throws Exception{Customer old=customer(id);State s=state.copy();s.customers.set(s.customers.indexOf(old),new Customer(id,text(name,120,true),text(phone,60,false),text(notes,1000,false),old.archived()));commit(s);}
    public void archive(long id,boolean value)throws Exception{Customer old=customer(id);if(value&&balance(id)!=0)throw new IllegalArgumentException("يجب تسديد الرصيد قبل الأرشفة");State s=state.copy();s.customers.set(s.customers.indexOf(old),new Customer(id,old.name(),old.phone(),old.notes(),value));commit(s);}
    public List<Customer> search(String term,boolean includeArchived){String q=term.strip().toLowerCase(Locale.ROOT);return state.customers.stream().filter(c->(includeArchived||!c.archived())&&(c.name().toLowerCase(Locale.ROOT).contains(q)||c.phone().contains(q))).sorted(Comparator.comparing(Customer::name)).toList();}
    public static long amount(String text){StringBuilder b=new StringBuilder();for(char c:text.strip().toCharArray()){int digit=Character.digit(c,10);if(digit>=0)b.append(digit);else if(c==','||c=='٬'||c==' ')continue;else throw new IllegalArgumentException("أدخل مبلغاً صحيحاً بالدينار");}try{long x=Long.parseLong(b.toString());checkAmount(x);return x;}catch(NumberFormatException e){throw new IllegalArgumentException("أدخل مبلغاً صحيحاً بالدينار");}}
    private static void checkAmount(long x){if(x<=0||x>MAX_AMOUNT)throw new IllegalArgumentException("المبلغ يجب أن يكون موجباً وضمن الحد المسموح");}
    public long addEntry(long cid,Kind kind,long amount,LocalDate date,LocalDate due,String description)throws Exception{Customer c=customer(cid);if(c.archived())throw new IllegalArgumentException("الحساب مؤرشف");if(kind==Kind.REVERSAL)throw new IllegalArgumentException("استخدم التصحيح");checkAmount(amount);if(date==null||date.isAfter(LocalDate.now()))throw new IllegalArgumentException("تاريخ العملية يجب ألا يكون مستقبلياً");if(kind==Kind.PAYMENT){due=null;if(amount>balance(cid))throw new IllegalArgumentException("التسديد يتجاوز الرصيد المستحق");}if(due!=null&&due.isBefore(date))throw new IllegalArgumentException("موعد التسديد قبل تاريخ الدين");State s=state.copy();long id=next(s);s.entries.add(new Entry(id,cid,kind,amount,date,due,text(description,1000,false),0));commit(s);return id;}
    private static long next(State s){return s.entries.stream().mapToLong(Entry::id).max().orElse(0)+1;}
    public void reverse(long id,String reason)throws Exception{Entry original=state.entries.stream().filter(e->e.id()==id).findFirst().orElseThrow(()->new IllegalArgumentException("الحركة غير موجودة"));if(customer(original.customerId()).archived())throw new IllegalArgumentException("استعد الحساب من الأرشيف أولاً");if(original.kind()==Kind.REVERSAL||state.entries.stream().anyMatch(e->e.reversesId()==id))throw new IllegalArgumentException("لا يمكن عكس هذه الحركة مرة أخرى");State s=state.copy();s.entries.add(new Entry(next(s),original.customerId(),Kind.REVERSAL,original.amount(),LocalDate.now(),null,text(reason,1000,true),id));commit(s);}
    private static Map<Long,Entry> map(State s){Map<Long,Entry> m=new HashMap<>();for(Entry e:s.entries)m.put(e.id(),e);return m;}
    static long delta(Entry e,Map<Long,Entry> m){return switch(e.kind()){case DEBT->e.amount();case PAYMENT->-e.amount();case REVERSAL->m.get(e.reversesId()).kind()==Kind.DEBT?-e.amount():e.amount();};}
    public long delta(Entry e){return delta(e,map(state));}
    public long balance(long cid){return balances().getOrDefault(cid,0L);}
    public Map<Long,Long> balances(){Map<Long,Long> out=new HashMap<>();Map<Long,Entry> m=map(state);for(Entry e:state.entries)out.merge(e.customerId(),delta(e,m),Math::addExact);return out;}
    public long total(){return balances().values().stream().mapToLong(Long::longValue).sum();}
    public List<Entry> statement(long cid){return state.entries.stream().filter(e->e.customerId()==cid).sorted(order()).toList();}
    private static Comparator<Entry> order(){return Comparator.comparing(Entry::date).thenComparingLong(Entry::id);}
    public record Totals(long debts,long payments,long correction,long net){}
    public Totals totals(LocalDate from,LocalDate to){if(from.isAfter(to))throw new IllegalArgumentException("الفترة غير صحيحة");long d=0,p=0,r=0;Map<Long,Entry> m=map(state);for(Entry e:state.entries){if(e.date().isBefore(from)||e.date().isAfter(to))continue;switch(e.kind()){case DEBT->d+=e.amount();case PAYMENT->p+=e.amount();case REVERSAL->r+=delta(e,m);}}return new Totals(d,p,r,d-p+r);}
    public record Due(long customerId,long entryId,LocalDate date,long remaining){}
    /** Allocate active payments to oldest active debt first (FIFO). */
    public List<Due> due(LocalDate through){Set<Long> reversed=new HashSet<>();for(Entry e:state.entries)if(e.kind()==Kind.REVERSAL)reversed.add(e.reversesId());Map<Long,Long> payments=new HashMap<>();for(Entry e:state.entries)if(e.kind()==Kind.PAYMENT&&!reversed.contains(e.id()))payments.merge(e.customerId(),e.amount(),Long::sum);List<Due> out=new ArrayList<>();for(Entry e:state.entries.stream().filter(x->x.kind()==Kind.DEBT&&!reversed.contains(x.id())).sorted(order()).toList()){long available=payments.getOrDefault(e.customerId(),0L),used=Math.min(available,e.amount());payments.put(e.customerId(),available-used);long left=e.amount()-used;if(left>0&&e.due()!=null&&!e.due().isAfter(through))out.add(new Due(e.customerId(),e.id(),e.due(),left));}out.sort(Comparator.comparing(Due::date));return out;}
    /** Ranges use the local calendar date. Upcoming ranges deliberately exclude overdue debts. */
    public List<Due> dueForRange(LocalDate today,int range){
        return switch(range){
            case 0 -> due(today.minusDays(1));
            case 1 -> due(today);
            case 2,3 -> due(today.plusDays(range==2?7:30)).stream().filter(d->!d.date().isBefore(today)).toList();
            default -> throw new IllegalArgumentException("فترة غير صالحة");
        };
    }
    public String shop(){return state.settings.getOrDefault("shop","متجري");}
    public void setShop(String shop)throws Exception{State s=state.copy();s.settings.put("shop",text(shop,120,true));commit(s);}
    public boolean initialized(){return state.settings.containsKey("hash");}
    private static byte[] derive(char[] pass,byte[] salt)throws Exception{PBEKeySpec spec=new PBEKeySpec(pass,salt,210000,256);try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}finally{spec.clearPassword();}}
    public boolean authenticate(char[] pass)throws Exception{if(!initialized())return false;return MessageDigest.isEqual(Base64.getDecoder().decode(state.settings.get("hash")),derive(pass,Base64.getDecoder().decode(state.settings.get("salt"))));}
    public void setPassword(char[] old,char[] pass)throws Exception{if(initialized()&&!authenticate(old))throw new IllegalArgumentException("كلمة المرور الحالية غير صحيحة");if(pass.length<6||pass.length>128)throw new IllegalArgumentException("كلمة المرور من 6 إلى 128 حرفاً");State s=state.copy();byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);s.settings.put("salt",Base64.getEncoder().encodeToString(salt));s.settings.put("hash",Base64.getEncoder().encodeToString(derive(pass,salt)));commit(s);}
    public void backup(Path target)throws Exception{Snapshot.write(target,state);}
    public void restore(Path source,Path safety)throws Exception{State incoming=Snapshot.read(source);validate(incoming);if(!incoming.settings.containsKey("hash"))throw new IllegalArgumentException("النسخة لا تحتوي إعدادات حماية");if(source.toAbsolutePath().normalize().equals(safety.toAbsolutePath().normalize()))throw new IllegalArgumentException("اختر مساراً آخر للنسخة الوقائية");backup(safety);commit(incoming);}
    /** Delete empty customer accounts; archive settled accounts with history. */
    public boolean deleteCustomer(long id)throws Exception{customer(id);if(balance(id)!=0)throw new IllegalArgumentException("لا يمكن حذف زبون عليه دين. سدّد الرصيد أولاً");if(state.entries.stream().anyMatch(e->e.customerId()==id)){archive(id,true);return false;}State next=state.copy();next.customers.removeIf(c->c.id()==id);commit(next);return true;}
    /** Restore one notebook only, without replacing global PIN or notebook identity. */
    public void restoreNotebook(Path source,Path safety)throws Exception{State incoming=Snapshot.read(source);validate(incoming);incoming.settings.remove("hash");incoming.settings.remove("salt");incoming.settings.put("shop",shop());if(source.toAbsolutePath().normalize().equals(safety.toAbsolutePath().normalize()))throw new IllegalArgumentException("اختر مساراً آخر");backup(safety);commit(incoming);}
    static void validate(State s){Set<Long> ids=new HashSet<>();Map<Long,Customer> cs=new HashMap<>();for(Customer c:s.customers){if(c.id()<=0||!ids.add(c.id()))throw new IllegalArgumentException("معرف زبون غير صالح");text(c.name(),120,true);text(c.phone(),60,false);text(c.notes(),1000,false);cs.put(c.id(),c);}Map<Long,Entry> m=new HashMap<>();Set<Long> reversed=new HashSet<>();long last=0;for(Entry e:s.entries){if(e.id()<=last||!cs.containsKey(e.customerId())||e.date()==null||e.kind()==null)throw new IllegalArgumentException("سجل غير صالح");last=e.id();checkAmount(e.amount());text(e.description(),1000,false);if(e.kind()==Kind.REVERSAL){Entry o=m.get(e.reversesId());if(o==null||o.kind()==Kind.REVERSAL||o.customerId()!=e.customerId()||o.amount()!=e.amount()||e.date().isBefore(o.date())||!reversed.add(o.id())||e.description().isBlank())throw new IllegalArgumentException("تصحيح غير صالح");}else if(e.reversesId()!=0)throw new IllegalArgumentException("مرجع غير صالح");if(e.due()!=null&&(e.kind()!=Kind.DEBT||e.due().isBefore(e.date())))throw new IllegalArgumentException("موعد غير صالح");m.put(e.id(),e);}Map<Long,Long> b=new HashMap<>();for(Entry e:s.entries.stream().sorted(order()).toList()){long v=b.merge(e.customerId(),delta(e,m),Math::addExact);if(v<0)throw new IllegalArgumentException("العملية تجعل الرصيد سالباً في تاريخ من كشف الحساب");}for(Customer c:s.customers)if(c.archived()&&b.getOrDefault(c.id(),0L)!=0)throw new IllegalArgumentException("حساب مؤرشف برصيد قائم");if(s.settings.containsKey("hash")!=s.settings.containsKey("salt"))throw new IllegalArgumentException("إعدادات حماية ناقصة");if(s.settings.containsKey("hash")&&(Base64.getDecoder().decode(s.settings.get("hash")).length!=32||Base64.getDecoder().decode(s.settings.get("salt")).length!=16))throw new IllegalArgumentException("إعدادات حماية تالفة");}
    public void close()throws Exception{store.close();}
}
