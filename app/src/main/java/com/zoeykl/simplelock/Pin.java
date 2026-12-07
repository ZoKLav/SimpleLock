package com.zoeykl.simplelock;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.nio.ByteBuffer;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Pin {
    static final int MAX_LENGTH=32;
    static final int ROUNDS=210000;
    private static final String CREDENTIAL="pin.encrypted";
    private static final String ALIAS="simplelock.pin.v1";
    static boolean set(Context c) { return Store.of(c).contains(CREDENTIAL); }
    static boolean valid(String text) {
        return text!=null && text.length()>=4 && text.length()<=MAX_LENGTH
            && text.chars().allMatch(ch->ch>=32 && ch<=126) && !text.trim().isEmpty();
    }
    static boolean usesKeyboard(Context c) { return Store.of(c).getBoolean("pin.keyboard",false); }

    static byte[] derive(char[] digits, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec=new PBEKeySpec(digits,salt,ROUNDS,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); Arrays.fill(digits,'\0'); }
    }
    static final class Credential {
        final String envelope;
        final boolean keyboard;
        Credential(String envelope,boolean keyboard) { this.envelope=envelope; this.keyboard=keyboard; }
    }
    private static SecretKey key(boolean create) throws GeneralSecurityException {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");
        try { store.load(null); }
        catch (java.io.IOException e) { throw new GeneralSecurityException(e); }
        SecretKey key=(SecretKey)store.getKey(ALIAS,null);
        if (key!=null) return key;
        if (!create) throw new GeneralSecurityException("PIN key unavailable");
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return generator.generateKey();
    }
    static Credential create(char[] digits) throws GeneralSecurityException {
        boolean keyboard=false;
        for (char ch:digits) if (ch<'0' || ch>'9') { keyboard=true; break; }
        byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
        byte[] hash=derive(digits,salt);
        byte[] verifier=ByteBuffer.allocate(48).put(salt).put(hash).array();
        try {
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key(true));
            byte[] encrypted=cipher.doFinal(verifier), iv=cipher.getIV();
            if (iv.length!=12) throw new GeneralSecurityException("Unexpected AES-GCM IV");
            byte[] envelope=ByteBuffer.allocate(1+iv.length+encrypted.length).put((byte)1).put(iv).put(encrypted).array();
            return new Credential(Base64.encodeToString(envelope,Base64.NO_WRAP),keyboard);
        } finally { Arrays.fill(verifier,(byte)0); Arrays.fill(hash,(byte)0); }
    }
    static boolean save(Context c,Credential credential) {
        return Store.of(c).edit().putString(CREDENTIAL,credential.envelope).putBoolean("pin.keyboard",credential.keyboard)
            .remove("failures").remove("retryAt").commit();
    }
    static boolean matches(Context c,char[] digits) {
        byte[] verifier=null,actual=null,expected=null;
        try {
            byte[] envelope=Base64.decode(Store.of(c).getString(CREDENTIAL,""),Base64.DEFAULT);
            if (envelope.length!=77 || envelope[0]!=1) return false;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,envelope,1,12));
            verifier=cipher.doFinal(envelope,13,envelope.length-13);
            expected=Arrays.copyOfRange(verifier,16,48);
            actual=derive(digits,Arrays.copyOf(verifier,16));
            return MessageDigest.isEqual(expected,actual);
        } catch (GeneralSecurityException | IllegalArgumentException e) { return false; }
        finally {
            Arrays.fill(digits,'\0');
            if (verifier!=null) Arrays.fill(verifier,(byte)0);
            if (actual!=null) Arrays.fill(actual,(byte)0);
            if (expected!=null) Arrays.fill(expected,(byte)0);
        }
    }
    static void remove(Context c) {
        Store.of(c).edit().remove(CREDENTIAL).remove("pin.keyboard").remove("failures").remove("retryAt").commit();
    }
    static long remaining(Context c) {
        return Math.max(0,(Store.of(c).getLong("retryAt",0)-System.currentTimeMillis()+999)/1000);
    }
    static void attempt(Context c,boolean success) {
        SharedPreferences p=Store.of(c);
        int n=success ? 0 : Math.min(10,p.getInt("failures",0)+1);
        long wait=n<5 ? 0 : Math.min(300000L,15000L<<(n-5));
        p.edit().putInt("failures",n).putLong("retryAt",wait==0 ? 0 : System.currentTimeMillis()+wait).commit();
    }
    private Pin() {}
}
