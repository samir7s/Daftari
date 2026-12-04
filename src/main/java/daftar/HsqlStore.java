package daftar;
import static daftar.Model.*;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
final class HsqlStore implements Store {
    private final Connection c;
    HsqlStore(Path db)throws SQLException {try{Class.forName("org.hsqldb.jdbcDriver");}catch(ClassNotFoundException e){throw new SQLException(e);}c=DriverManager.getConnection("jdbc:hsqldb:file:"+db.toAbsolutePath()+";shutdown=true", "SA", "");try(Statement s=c.createStatement()){
        s.execute("SET WRITE_DELAY 0");
        DatabaseMetaData meta=c.getMetaData();
        try(ResultSet r=meta.getTables(null,"PUBLIC","CUSTOMERS",null)){
            if(!r.next()){
                s.execute("CREATE CACHED TABLE customers(id BIGINT PRIMARY KEY,name VARCHAR(120) NOT NULL,phone VARCHAR(60) NOT NULL,notes VARCHAR(1000) NOT NULL,archived INTEGER NOT NULL, CHECK(archived IN(0,1)))");
                s.execute("CREATE CACHED TABLE ledger_entries(id BIGINT PRIMARY KEY,customer_id BIGINT NOT NULL,entry_kind VARCHAR(12) NOT NULL,amount BIGINT NOT NULL,txn_date VARCHAR(10) NOT NULL,due_date VARCHAR(10),description VARCHAR(1000) NOT NULL,reverses_id BIGINT, UNIQUE(reverses_id), FOREIGN KEY(customer_id) REFERENCES customers(id), FOREIGN KEY(reverses_id) REFERENCES ledger_entries(id), CHECK(entry_kind IN('DEBT','PAYMENT','REVERSAL')), CHECK(amount>0))");
                s.execute("CREATE INDEX idx_entries_customer ON ledger_entries(customer_id,txn_date,id)");
                s.execute("CREATE TABLE settings(setting_key VARCHAR(100) PRIMARY KEY,setting_value VARCHAR(1024) NOT NULL)");
            }
        }
    }}
    public State load()throws SQLException {State out=new State();try(Statement s=c.createStatement()){
        try(ResultSet r=s.executeQuery("SELECT * FROM customers ORDER BY id")){while(r.next())out.customers.add(new Customer(r.getLong("id"),r.getString("name"),r.getString("phone"),r.getString("notes"),r.getInt("archived")!=0));}
        try(ResultSet r=s.executeQuery("SELECT * FROM ledger_entries ORDER BY id")){while(r.next()){String due=r.getString("due_date");out.entries.add(new Entry(r.getLong("id"),r.getLong("customer_id"),Kind.valueOf(r.getString("entry_kind")),r.getLong("amount"),LocalDate.parse(r.getString("txn_date")),due==null?null:LocalDate.parse(due),r.getString("description"),r.getLong("reverses_id")));}}
        try(ResultSet r=s.executeQuery("SELECT * FROM settings")){while(r.next())out.settings.put(r.getString(1),r.getString(2));}}return out;}
    public void save(State s)throws SQLException {c.setAutoCommit(false);try{
        try(Statement st=c.createStatement()){st.execute("DELETE FROM ledger_entries WHERE entry_kind='REVERSAL'");st.execute("DELETE FROM ledger_entries");st.execute("DELETE FROM customers");st.execute("DELETE FROM settings");}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO customers VALUES(?,?,?,?,?)")){for(Customer x:s.customers){p.setLong(1,x.id());p.setString(2,x.name());p.setString(3,x.phone());p.setString(4,x.notes());p.setInt(5,x.archived()?1:0);p.addBatch();}p.executeBatch();}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO ledger_entries VALUES(?,?,?,?,?,?,?,?)")){for(Entry x:s.entries){p.setLong(1,x.id());p.setLong(2,x.customerId());p.setString(3,x.kind().name());p.setLong(4,x.amount());p.setString(5,x.date().toString());p.setString(6,x.due()==null?null:x.due().toString());p.setString(7,x.description());if(x.reversesId()==0)p.setNull(8,Types.BIGINT);else p.setLong(8,x.reversesId());p.executeUpdate();}}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO settings VALUES(?,?)")){for(var x:s.settings.entrySet()){p.setString(1,x.getKey());p.setString(2,x.getValue());p.addBatch();}p.executeBatch();}c.commit();
    }catch(SQLException|RuntimeException e){c.rollback();throw e;}finally{c.setAutoCommit(true);}}
    public String label(){return "HSQLDB / JDBC";}public void close()throws SQLException{c.close();}
}
