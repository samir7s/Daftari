package daftar;
import static daftar.Model.*;
import java.io.*;
import java.nio.file.*;
import java.nio.channels.*;
import java.security.*;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Atomic local snapshot, plus optional relational SQLite storage. */
public interface Store extends AutoCloseable {
    State load() throws Exception;
    void save(State s) throws Exception;
    String label();
    default void close() throws Exception {}
    static Store open(Path folder) throws Exception {
        Files.createDirectories(folder);
        Path file=folder.resolve("daftar.data"), db=folder.resolve("daftar.sqlite");
        if(Files.exists(file)&&Files.exists(db)) throw new IOException("Both storage types exist. Choose a separate data folder.");
        if(Files.exists(file)) return new FileStore(file);
        boolean driver=false;
        try { Class.forName("org.sqlite.JDBC"); driver=true; } catch(ClassNotFoundException | LinkageError e) { if(Files.exists(db)) throw new IOException("SQLite driver unavailable; existing database was not modified.",e); }
        if (Files.exists(db)) return new SqliteStore(db);
        Path hsql=folder.resolve("daftar-db");
        if (Files.exists(folder.resolve("daftar-db.properties"))) return new HsqlStore(hsql);
        if (driver) return new SqliteStore(db);
        try { Class.forName("org.hsqldb.jdbcDriver"); }
        catch(ClassNotFoundException e) { throw new IOException("Database driver missing. Keep dist/lib/hsqldb.jar with the application.",e); }
        return new HsqlStore(hsql);
    }
}
final class FileStore implements Store {
    final Path file;
    FileStore(Path file){this.file=file;}
    public State load() throws Exception {return Files.exists(file)?Snapshot.read(file):new State();}
    public void save(State s) throws Exception {Snapshot.write(file,s);}
    public String label(){return "Local atomic file";}
}
/** Versioned binary backup, length limits and SHA-256 integrity check; no Java deserialization. */
final class Snapshot {
    static final int MAGIC=0x44414654, VERSION=1, MAX=128*1024*1024;
    static void write(Path target,State s) throws Exception {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(DataOutputStream d=new DataOutputStream(bytes)) {
            d.writeInt(s.customers.size()); for(Customer c:s.customers){d.writeLong(c.id());d.writeUTF(c.name());d.writeUTF(c.phone());d.writeUTF(c.notes());d.writeBoolean(c.archived());}
            d.writeInt(s.entries.size()); for(Entry e:s.entries){d.writeLong(e.id());d.writeLong(e.customerId());d.writeUTF(e.kind().name());d.writeLong(e.amount());d.writeUTF(e.date().toString());d.writeUTF(e.due()==null?"":e.due().toString());d.writeUTF(e.description());d.writeLong(e.reversesId());}
            d.writeInt(s.settings.size());for(var p:s.settings.entrySet()){d.writeUTF(p.getKey());d.writeUTF(p.getValue());}
        }
        byte[] payload=bytes.toByteArray();if(payload.length>MAX)throw new IOException("Data exceeds size limit");
        Path abs=target.toAbsolutePath();Files.createDirectories(abs.getParent());Path tmp=Files.createTempFile(abs.getParent(),"daftar-",".tmp");
        try {try(FileOutputStream f=new FileOutputStream(tmp.toFile());DataOutputStream d=new DataOutputStream(f)){d.writeInt(MAGIC);d.writeInt(VERSION);d.writeInt(payload.length);d.write(payload);d.write(MessageDigest.getInstance("SHA-256").digest(payload));d.flush();f.getFD().sync();}
            Files.move(tmp,abs,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally {Files.deleteIfExists(tmp);}
    }
    static int count(DataInputStream d,int max)throws IOException{int n=d.readInt();if(n<0||n>max)throw new IOException("Invalid count");return n;}
    static State read(Path file) throws Exception {
        if(Files.size(file)>MAX+44)throw new IOException("File too large");
        try(DataInputStream d=new DataInputStream(Files.newInputStream(file))){if(d.readInt()!=MAGIC||d.readInt()!=VERSION)throw new IOException("Unknown backup format");int n=count(d,MAX);byte[] b=d.readNBytes(n),hash=d.readNBytes(32);if(b.length!=n||hash.length!=32||d.read()!=-1||!MessageDigest.isEqual(hash,MessageDigest.getInstance("SHA-256").digest(b)))throw new IOException("Damaged backup");
            try(DataInputStream x=new DataInputStream(new ByteArrayInputStream(b))){State s=new State();int c=count(x,1000000);for(int i=0;i<c;i++)s.customers.add(new Customer(x.readLong(),x.readUTF(),x.readUTF(),x.readUTF(),x.readBoolean()));int k=count(x,2000000);for(int i=0;i<k;i++){long id=x.readLong(),cid=x.readLong();Kind kind=Kind.valueOf(x.readUTF());long amount=x.readLong();LocalDate date=LocalDate.parse(x.readUTF());String due=x.readUTF();s.entries.add(new Entry(id,cid,kind,amount,date,due.isEmpty()?null:LocalDate.parse(due),x.readUTF(),x.readLong()));}int z=count(x,100);for(int i=0;i<z;i++){if(s.settings.put(x.readUTF(),x.readUTF())!=null)throw new IOException("Duplicate setting");}if(x.read()!=-1)throw new IOException("Unexpected data");return s;}
        }
    }
}
final class SqliteStore implements Store {
    private final Connection c;
    SqliteStore(Path db)throws SQLException {c=DriverManager.getConnection("jdbc:sqlite:"+db.toAbsolutePath());try(Statement s=c.createStatement()){
        s.execute("PRAGMA foreign_keys=ON");s.execute("PRAGMA busy_timeout=5000");
        s.execute("CREATE TABLE IF NOT EXISTS customers(id INTEGER PRIMARY KEY,name TEXT NOT NULL,phone TEXT NOT NULL,notes TEXT NOT NULL,archived INTEGER NOT NULL CHECK(archived IN(0,1)))");
        s.execute("CREATE TABLE IF NOT EXISTS ledger_entries(id INTEGER PRIMARY KEY,customer_id INTEGER NOT NULL REFERENCES customers(id),type TEXT NOT NULL CHECK(type IN('DEBT','PAYMENT','REVERSAL')),amount INTEGER NOT NULL CHECK(amount>0),date TEXT NOT NULL,due TEXT,description TEXT NOT NULL,reverses_id INTEGER UNIQUE REFERENCES ledger_entries(id))");
        s.execute("CREATE INDEX IF NOT EXISTS idx_entries_customer ON ledger_entries(customer_id,date,id)");s.execute("CREATE TABLE IF NOT EXISTS settings(key TEXT PRIMARY KEY,value TEXT NOT NULL)");}}
    public State load()throws SQLException {State out=new State();try(Statement s=c.createStatement()){
        try(ResultSet r=s.executeQuery("SELECT * FROM customers ORDER BY id")){while(r.next())out.customers.add(new Customer(r.getLong("id"),r.getString("name"),r.getString("phone"),r.getString("notes"),r.getInt("archived")!=0));}
        try(ResultSet r=s.executeQuery("SELECT * FROM ledger_entries ORDER BY id")){while(r.next()){String due=r.getString("due");out.entries.add(new Entry(r.getLong("id"),r.getLong("customer_id"),Kind.valueOf(r.getString("type")),r.getLong("amount"),LocalDate.parse(r.getString("date")),due==null?null:LocalDate.parse(due),r.getString("description"),r.getLong("reverses_id")));}}
        try(ResultSet r=s.executeQuery("SELECT * FROM settings")){while(r.next())out.settings.put(r.getString(1),r.getString(2));}}return out;}
    public void save(State s)throws SQLException {c.setAutoCommit(false);try{
        try(Statement st=c.createStatement()){st.execute("DELETE FROM ledger_entries WHERE type='REVERSAL'");st.execute("DELETE FROM ledger_entries");st.execute("DELETE FROM customers");st.execute("DELETE FROM settings");}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO customers VALUES(?,?,?,?,?)")){for(Customer x:s.customers){p.setLong(1,x.id());p.setString(2,x.name());p.setString(3,x.phone());p.setString(4,x.notes());p.setInt(5,x.archived()?1:0);p.addBatch();}p.executeBatch();}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO ledger_entries VALUES(?,?,?,?,?,?,?,?)")){for(Entry x:s.entries){p.setLong(1,x.id());p.setLong(2,x.customerId());p.setString(3,x.kind().name());p.setLong(4,x.amount());p.setString(5,x.date().toString());p.setString(6,x.due()==null?null:x.due().toString());p.setString(7,x.description());if(x.reversesId()==0)p.setNull(8,Types.INTEGER);else p.setLong(8,x.reversesId());p.executeUpdate();}}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO settings VALUES(?,?)")){for(var x:s.settings.entrySet()){p.setString(1,x.getKey());p.setString(2,x.getValue());p.addBatch();}p.executeBatch();}c.commit();
    }catch(SQLException|RuntimeException e){c.rollback();throw e;}finally{c.setAutoCommit(true);}}
    public String label(){return "SQLite / JDBC";}public void close()throws SQLException{c.close();}
}
