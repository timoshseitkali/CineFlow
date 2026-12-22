package kz.cineflow.infrastructure;

import kz.cineflow.application.usecase.Passwords;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.util.HexFormat;

public final class Pbkdf2 implements Passwords {
    private final HexFormat hex=HexFormat.of();
    private byte[] derive(char[] pass,byte[] salt) {
        var spec=new PBEKeySpec(pass,salt,600000,256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch(GeneralSecurityException e){ throw new IllegalStateException(e); }
        finally { spec.clearPassword(); }
    }
    public String encode(char[] pass){
        byte[] salt=new byte[16];
        new SecureRandom().nextBytes(salt);
        return hex.formatHex(salt)+":"+hex.formatHex(derive(pass,salt));
    }
    public boolean matches(char[] pass,String encoded){
        String[] parts=encoded.split(":");
        return MessageDigest.isEqual(hex.parseHex(parts[1]),derive(pass,hex.parseHex(parts[0])));
    }
}
