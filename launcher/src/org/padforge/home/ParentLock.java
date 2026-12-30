package org.padforge.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Base64;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** The parent PIN, which the owner may also do without. Only a salted, slow hash is stored. */
final class ParentLock {
    // Kept modest so a weak tablet does not freeze. No iteration count can protect a short
    // PIN by itself; the hash stays in the app's private storage.
    private static final int ITERATIONS = 20_000;
    private static final int FREE_TRIES = 5;
    private static final long WAIT_MS = 30_000;

    private final SharedPreferences prefs;

    ParentLock(Context context) {
        prefs = context.getSharedPreferences("lock", Context.MODE_PRIVATE);
    }

    boolean isSet() {
        return prefs.contains("hash");
    }

    /** The owner chose to have no PIN, so do not ask them to make one again. */
    boolean isRemoved() {
        return prefs.getBoolean("no_pin", false);
    }

    void remove() {
        prefs.edit()
                .remove("salt")
                .remove("hash")
                .remove("until")
                .putInt("wrong", 0)
                .putBoolean("no_pin", true)
                .apply();
    }

    void set(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs.edit()
                .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("hash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP))
                .putInt("wrong", 0)
                .remove("no_pin")
                .apply();
    }

    /** Seconds still to wait after too many wrong tries, or 0. */
    int waitSeconds() {
        long left = prefs.getLong("until", 0) - SystemClock.elapsedRealtime();
        // A value further ahead than one wait is left over from before a restart.
        return left > 0 && left <= WAIT_MS ? (int) ((left + 999) / 1000) : 0;
    }

    boolean check(String pin) {
        if (waitSeconds() > 0) return false;
        byte[] salt = Base64.decode(prefs.getString("salt", ""), Base64.NO_WRAP);
        byte[] stored = Base64.decode(prefs.getString("hash", ""), Base64.NO_WRAP);
        if (MessageDigest.isEqual(stored, hash(pin, salt))) {
            prefs.edit().putInt("wrong", 0).remove("until").apply();
            return true;
        }
        int wrong = prefs.getInt("wrong", 0) + 1;
        SharedPreferences.Editor edit = prefs.edit().putInt("wrong", wrong);
        if (wrong >= FREE_TRIES) edit.putLong("until", SystemClock.elapsedRealtime() + WAIT_MS);
        edit.apply();
        return false;
    }

    private static byte[] hash(String pin, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
