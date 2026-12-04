package daftar;
import java.nio.file.*;
import java.util.*;

/** Each notebook has its own relational database; identity is independent of its display name. */
final class Notebooks {
    final Path root, books, trash;
    record Book(String id,String name){public String toString(){return name;}}
    Notebooks(Path root)throws Exception{this.root=root;books=root.resolve("notebooks");trash=root.resolve("deleted-notebooks");Files.createDirectories(books);Files.createDirectories(trash);}
    Path folder(String id){return books.resolve(UUID.fromString(id).toString());}
    Ledger open(String id)throws Exception{Path f=folder(id);if(!Files.isDirectory(f))throw new IllegalArgumentException("الدفتر غير موجود");return new Ledger(Store.open(f));}
    List<Book> list(String active,Ledger ledger)throws Exception{List<Book> out=new ArrayList<>();try(var dirs=Files.list(books)){for(Path p:dirs.filter(Files::isDirectory).toList()){String id=p.getFileName().toString();try{UUID.fromString(id);}catch(IllegalArgumentException e){continue;}if(id.equals(active)&&ledger!=null)out.add(new Book(id,ledger.shop()));else try(Ledger l=open(id)){out.add(new Book(id,l.shop()));}}}out.sort(Comparator.comparing(Book::name).thenComparing(Book::id));return out;}
    Book create(String name)throws Exception{String clean=name.strip();if(clean.isEmpty()||clean.length()>80)throw new IllegalArgumentException("اسم الدفتر مطلوب (حتى 80 حرفاً)");String id=UUID.randomUUID().toString();Path tmp=Files.createTempDirectory(root,"new-book-");try{try(Ledger l=new Ledger(Store.open(tmp))){l.setShop(clean);}Files.move(tmp,folder(id),StandardCopyOption.ATOMIC_MOVE);return new Book(id,clean);}finally{if(Files.exists(tmp))try(var files=Files.walk(tmp)){for(Path p:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}}
    Path remove(String id)throws Exception{Path from=folder(id);return Files.move(from,trash.resolve(id+"-"+UUID.randomUUID()),StandardCopyOption.ATOMIC_MOVE);}
    Book importBackup(String name,Path source)throws Exception{Book b=create(name);try(Ledger l=open(b.id())){l.restoreNotebook(source,root.resolve("import-safety-"+b.id()+".backup"));return b;}catch(Exception ex){remove(b.id());throw ex;}}
}
