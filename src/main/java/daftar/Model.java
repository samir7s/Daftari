package daftar;
import java.time.*;
import java.util.*;

/** Domain objects. All amounts are whole Iraqi dinars. */
public final class Model {
    private Model() {}
    public record Customer(long id, String name, String phone, String notes, boolean archived) {}
    public enum Kind { DEBT, PAYMENT, REVERSAL }
    public record Entry(long id, long customerId, Kind kind, long amount, LocalDate date,
                        LocalDate due, String description, long reversesId) {}
    public static final class State {
        public final List<Customer> customers = new ArrayList<>();
        public final List<Entry> entries = new ArrayList<>();
        public final Map<String,String> settings = new TreeMap<>();
        public State copy() { State s=new State(); s.customers.addAll(customers); s.entries.addAll(entries); s.settings.putAll(settings); return s; }
    }
}
