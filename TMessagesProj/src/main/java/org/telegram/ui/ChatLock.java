package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;

/**
 * FastGram: alohida chatni telefon qulfi (barmoq izi / PIN) bilan yopish. Ro'yxat faqat shu telefonda.
 * shortcut: faqat chat oynasini yopadi; chatlar ro'yxatidagi oxirgi xabar, qidiruv va bildirishnoma
 * ko'rinaveradi. Ularni ham yashirish kerak bo'lsa, DialogCell va NotificationsController.
 */
public final class ChatLock {
    /** Ilova fonga o'tganda oshadi: ochilgan qulflar yana yopiladi. */
    public static int epoch;
    public static boolean prompting;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("fastgram_chatlock", Context.MODE_PRIVATE);
    }

    private static String key(int account, long dialogId) {
        return UserConfig.getInstance(account).getClientUserId() + ":" + dialogId;
    }

    public static boolean isLocked(int account, long dialogId) {
        return prefs().getBoolean(key(account, dialogId), false);
    }

    public static void setLocked(int account, long dialogId, boolean locked) {
        if (locked) {
            prefs().edit().putBoolean(key(account, dialogId), true).apply();
        } else {
            prefs().edit().remove(key(account, dialogId)).apply();
        }
    }

    public static String menuText(int account, long dialogId) {
        return isLocked(account, dialogId) ? "Qulfni olib tashlash" : "Chatni qulflash";
    }

    /** Telefonda ekran qulfi (PIN, naqsh yoki barmoq izi) bormi. */
    public static boolean deviceSecured() {
        final LaunchActivity activity = LaunchActivity.instance;
        try {
            return activity != null && BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Exception e) {
            return false;
        }
    }

    public static void authenticate(Runnable success, Runnable failure) {
        if (prompting) {
            return;
        }
        final LaunchActivity activity = LaunchActivity.instance;
        final int allowed = BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
        try {
            if (activity == null || BiometricManager.from(activity).canAuthenticate(allowed) != BiometricManager.BIOMETRIC_SUCCESS) {
                Toast.makeText(ApplicationLoader.applicationContext, "Avval telefonga ekran qulfi (PIN yoki barmoq izi) qo'ying", Toast.LENGTH_LONG).show();
                failure.run();
                return;
            }
            prompting = true;
            new BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationError(int code, @NonNull CharSequence message) {
                    prompting = false;
                    failure.run();
                }

                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    prompting = false;
                    success.run();
                }
            }).authenticate(new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Qulflangan chat")
                    .setAllowedAuthenticators(allowed)
                    .build());
        } catch (Exception e) {
            prompting = false;
            FileLog.e(e);
            failure.run();
        }
    }
}
