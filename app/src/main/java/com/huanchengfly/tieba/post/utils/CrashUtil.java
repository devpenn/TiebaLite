package com.huanchengfly.tieba.post.utils;

import static com.huanchengfly.tieba.post.AppPlatformExtensionsKt.pendingIntentFlagMutable;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.huanchengfly.tieba.post.App;
import com.huanchengfly.tieba.post.MainActivityV2;

import android.content.ContentValues;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CrashUtil {
    public static final String TAG = "CrashUtil";

    public static void newCrash(Context context, Throwable throwable) {
        long time = getTime(context);
        saveException(context, throwable);
        if (System.currentTimeMillis() - time > 30 * 1000L) restart(context);
    }

    @Nullable
    private static PackageInfo getLocalPackageInfo(Context context) {
        PackageInfo packageInfo;
        try {
            packageInfo = context.getApplicationContext()
                    .getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return packageInfo;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static String getCrashReport(Context context, Throwable ex) {
        StringBuilder exceptionStr = new StringBuilder();
        PackageInfo pinfo = getLocalPackageInfo(context);
        if (pinfo != null) {
            if (ex != null) {
                //app版本信息
                exceptionStr.append("App Version：" + pinfo.versionName);
                exceptionStr.append("_" + pinfo.versionCode + "\n");
                //手机系统信息
                exceptionStr.append("OS Version：" + Build.VERSION.RELEASE);
                exceptionStr.append("_");
                exceptionStr.append(Build.VERSION.SDK_INT + "\n");
                //手机制造商
                exceptionStr.append("Vendor: " + Build.MANUFACTURER + "\n");
                //手机型号
                exceptionStr.append("Model: " + Build.MODEL + "\n");
                String errorStr = ex.getLocalizedMessage();
                if (TextUtils.isEmpty(errorStr)) {
                    errorStr = ex.getMessage();
                }
                if (TextUtils.isEmpty(errorStr)) {
                    errorStr = ex.toString();
                }
                exceptionStr.append("Exception: " + errorStr + "\n");
                StackTraceElement[] elements = ex.getStackTrace();
                if (elements != null) {
                    for (int i = 0; i < elements.length; i++) {
                        exceptionStr.append(elements[i].toString() + "\n");
                    }
                }
            } else {
                exceptionStr.append("no exception. Throwable is null\n");
            }
            return exceptionStr.toString();
        } else {
            return "";
        }
    }

    @SuppressWarnings("ApplySharedPref")
    private static void saveException(@NonNull Context context, Throwable throwable) {
        String report = getCrashReport(context, throwable);
        context.getSharedPreferences("crash", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .putLong("time", System.currentTimeMillis())
                .putString("message", getCrashMessage(throwable))
                .putString("crash", report)
                .commit();
        saveCrashToExternal(context, report);
    }

    private static String getCrashMessage(Throwable ex) {
        String errorStr = ex.getLocalizedMessage();
        if (TextUtils.isEmpty(errorStr)) {
            errorStr = ex.getMessage();
        }
        if (TextUtils.isEmpty(errorStr)) {
            errorStr = ex.toString();
        }
        return errorStr;
    }

    public static String getCrashMessage(Context context) {
        return context.getSharedPreferences("crash", Context.MODE_PRIVATE)
                .getString("message", "");
    }

    @SuppressWarnings("WrongConstant")
    private static void restart(@NonNull Context context) {
        Intent intent = new Intent(context.getApplicationContext(), MainActivityV2.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        AlarmManager mAlarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (mAlarmManager != null) {
            PendingIntent restartIntent = PendingIntent.getActivity(
                    context.getApplicationContext(),
                    0,
                    intent,
                    pendingIntentFlagMutable()
            );
            mAlarmManager.set(AlarmManager.RTC, System.currentTimeMillis() + 1000,
                    restartIntent);
        }
        ((App) context.getApplicationContext()).removeAllActivity();
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    public static long getTime(@NonNull Context context) {
        return context.getSharedPreferences("crash", Context.MODE_PRIVATE).getLong("time", 0L);
    }

    @Nullable
    public static String getCrash(@NonNull Context context) {
        return context.getSharedPreferences("crash", Context.MODE_PRIVATE).getString("crash", null);
    }

    public static void clear(@NonNull Context context) {
        context.getSharedPreferences("crash", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
    }

    /**
     * 启动时把上次崩溃的留档（内部存储）导出到 Download/TiebaLiteCrash，方便无 UI 入口时取证。
     */
    public static void exportLastCrash(@NonNull Context context) {
        try {
            String report = getCrash(context);
            if (report == null || report.isEmpty()) return;
            String fileName = "last_crash_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                    .format(new Date()) + ".txt";
            saveReportToExternal(context, report, fileName);
        } catch (Throwable ignored) {
        }
    }

    private static void saveCrashToExternal(Context context, String report) {
        String fileName = "crash_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                .format(new Date()) + ".txt";
        saveReportToExternal(context, report, fileName);
    }

    private static void saveReportToExternal(Context context, String report, String fileName) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/TiebaLiteCrash");
                Uri uri = context.getContentResolver()
                        .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null && report != null) {
                    OutputStream os = context.getContentResolver().openOutputStream(uri);
                    if (os != null) {
                        os.write(report.getBytes(StandardCharsets.UTF_8));
                        os.close();
                    }
                }
            } else {
                File dir = new File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "TiebaLiteCrash");
                if (dir.exists() || dir.mkdirs()) {
                    OutputStream os = new FileOutputStream(new File(dir, fileName));
                    os.write(report.getBytes(StandardCharsets.UTF_8));
                    os.close();
                }
            }
        } catch (Throwable ignored) {
            // 崩溃处理路径绝不能再抛
        }
    }

    public static class CrashHandler implements Thread.UncaughtExceptionHandler {
        @SuppressLint("StaticFieldLeak")
        private static CrashHandler sInstance = null;
        boolean crashing = false;
        private Thread.UncaughtExceptionHandler mDefaultHandler;
        private Context mContext;

        private CrashHandler() {
        }

        public static CrashHandler getInstance() {
            if (sInstance == null) {
                synchronized (CrashHandler.class) {
                    if (sInstance == null) {
                        synchronized (CrashHandler.class) {
                            sInstance = new CrashHandler();
                        }
                    }
                }
            }
            return sInstance;
        }

        /**
         * 初始化默认异常捕获
         *
         * @param context context
         */
        public void init(Context context) {
            mContext = context;
            mDefaultHandler = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler(this);
        }

        @Override
        public void uncaughtException(Thread t, Throwable e) {
            if (crashing) {
                return;
            }
            crashing = true;
            e.printStackTrace();
            if (!handleException(e) && mDefaultHandler != null) {
                mDefaultHandler.uncaughtException(t, e);
            }
        }

        private boolean handleException(Throwable e) {
            if (e == null) {
                return false;
            }
            try {
                newCrash(mContext, e);
            } catch (Exception ex) {
                return false;
            }
            return true;
        }
    }
}