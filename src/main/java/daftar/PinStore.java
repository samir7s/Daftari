package daftar;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import static daftar.Model.*;

/** One optional PIN for the entire application. No PIN is stored in a notebook. */
final class PinStore {
    private final FileStore store;
    private State state;
    PinStore(Path root)throws Exception {store=new FileStore(root.resolve("protection.data"));state=store.load();Ledger.validate(state);String mode=state.settings.get("mode");if(mode!=null&&!Set.of("none","pin").contains(mode)||enabled()!=state.settings.containsKey("hash"))throw new IllegalArgumentException("إعدادات الحماية غير صالحة");}
    boolean configured(){return state.settings.containsKey("mode");}
    boolean enabled(){return "pin".equals(state.settings.get("mode"));}
    static char[] normalize(char[] pin){char[] out=pin.clone();for(int i=0;i<out.length;i++){int n=Character.digit(out[i],10);if(n<0)throw new IllegalArgumentException("الرمز يجب أن يتكون من أرقام فقط");out[i]=(char)('0'+n);}return out;}
    private static byte[] derive(char[] pin,byte[] salt)throws Exception{char[] normalized=normalize(pin);PBEKeySpec spec=new PBEKeySpec(normalized,salt,210000,256);try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}finally{spec.clearPassword();Arrays.fill(normalized,'\0');}}
    boolean verify(char[] pin)throws Exception{if(!enabled())return true;try{return MessageDigest.isEqual(Base64.getDecoder().decode(state.settings.get("hash")),derive(pin,Base64.getDecoder().decode(state.settings.get("salt"))));}catch(IllegalArgumentException ex){return false;}}
    void change(char[] old,char[] pin,char[] confirmation)throws Exception{if(!verify(old))throw new IllegalArgumentException("الرمز الحالي غير صحيح");if(pin.length<4||pin.length>8)throw new IllegalArgumentException("اختر رمزاً من 4 إلى 8 أرقام");if(!Arrays.equals(normalize(pin),normalize(confirmation)))throw new IllegalArgumentException("الرمزان غير متطابقين");State next=new State();byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);next.settings.put("mode","pin");next.settings.put("salt",Base64.getEncoder().encodeToString(salt));next.settings.put("hash",Base64.getEncoder().encodeToString(derive(pin,salt)));store.save(next);state=next;}
    void disable(char[] old)throws Exception{if(!verify(old))throw new IllegalArgumentException("الرمز الحالي غير صحيح");State next=new State();next.settings.put("mode","none");store.save(next);state=next;}
}
