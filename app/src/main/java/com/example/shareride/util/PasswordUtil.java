package com.example.shareride.util;

import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordUtil {
    private static final int ITERATIONS=12000;
    private static final int KEY_LENGTH=256;
    private static final int SALT_BYTES=16;
    private static final String ALGORITHM="PBKDF2WithHmacSHA1";

    public static String newSalt() {
        byte[] bytes=new byte[SALT_BYTES];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    public static String hash(String password,String salt) {
        if(password==null||salt==null){
            return "";
        }
        try{
            PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),fromHex(salt),ITERATIONS,KEY_LENGTH);
            SecretKeyFactory factory=SecretKeyFactory.getInstance(ALGORITHM);
            return toHex(factory.generateSecret(spec).getEncoded());
        }catch(Exception e){
            return "";
        }
    }

    public static boolean matches(String password,String salt,String expected) {
        if(password==null||expected==null||salt==null){
            return false;
        }
        return expected.equals(hash(password,salt));
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder=new StringBuilder(bytes.length*2);
        for(byte value:bytes){
            String hex=Integer.toHexString(value&0xff);
            if(hex.length()==1){
                builder.append('0');
            }
            builder.append(hex);
        }
        return builder.toString();
    }

    private static byte[] fromHex(String hex) {
        int length=hex.length()/2;
        byte[] bytes=new byte[length];
        for(int i=0;i<length;i++){
            bytes[i]=(byte)Integer.parseInt(hex.substring(i*2,i*2+2),16);
        }
        return bytes;
    }
}
