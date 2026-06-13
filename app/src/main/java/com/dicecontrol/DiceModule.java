package com.dicecontrol;

import android.app.Application;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import java.util.Random;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class DiceModule implements IXposedHookLoadPackage {

    private static final String TAG = "WeChatDiceControl";
    private static final String WECHAT_PACKAGE = "com.tencent.mm";
    private static final String AUTHORITY = "com.dicecontrol.preferences";

    private static int sHookCount = 0;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!WECHAT_PACKAGE.equals(lpparam.packageName)) {
            return;
        }

        Log.i(TAG, "========== 微信骰子控制模块加载 ==========");
        sHookCount = 0;

        hookRandomInt();
        hookThreadLocalRandom();
        hookSecureRandom();

        Log.i(TAG, "========== Hook完成，共 " + sHookCount + " 个Hook ==========");
        Log.i(TAG, "读取配置: " + readConfig());
    }

    private void hookRandomInt() {
        try {
            XposedBridge.hookAllMethods(Random.class, "nextInt", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    handleNextInt(param);
                }
            });
            sHookCount++;
            Log.i(TAG, "✓ Hook Random.nextInt");
        } catch (Throwable t) {
            Log.e(TAG, "✗ Hook Random.nextInt 失败", t);
        }
    }

    private void hookThreadLocalRandom() {
        try {
            Class<?> clazz = Class.forName("java.util.concurrent.ThreadLocalRandom");
            XposedBridge.hookAllMethods(clazz, "nextInt", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                    handleNextInt(param);
                }
            });
            sHookCount++;
            Log.i(TAG, "✓ Hook ThreadLocalRandom.nextInt");
        } catch (Throwable t) {
            Log.i(TAG, "- ThreadLocalRandom 不可用");
        }
    }

    private void hookSecureRandom() {
        try {
            XposedBridge.hookAllMethods(
                Class.forName("java.security.SecureRandom"), "nextInt",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                        handleNextInt(param);
                    }
                }
            );
            sHookCount++;
            Log.i(TAG, "✓ Hook SecureRandom.nextInt");
        } catch (Throwable t) {
            Log.i(TAG, "- SecureRandom 不可用");
        }
    }

    private void handleNextInt(MethodHookParam param) {
        if (param.args.length != 1 || !(param.args[0] instanceof Integer)) return;
        int bound = (int) param.args[0];
        if (bound != 6) return;

        String config = readConfig();
        String[] parts = config.split("\\|");
        boolean enabled = "1".equals(parts[0]);
        int diceValue = 6;
        try { diceValue = Integer.parseInt(parts[1]); } catch (Exception ignored) {}

        if (!enabled) {
            Log.i(TAG, "[骰子] 模块已禁用，跳过");
            return;
        }

        int result = diceValue - 1;
        param.setResult(result);
        Log.i(TAG, "[骰子控制] nextInt(6) -> " + result + " (骰子点数: " + diceValue + ")");
    }

    /**
     * 通过 ContentProvider 跨进程读取配置
     * ContentProvider 运行在模块 App 进程中，可正常读取自己的 SharedPreferences
     */
    private String readConfig() {
        try {
            Application app = getApplication();
            if (app == null) {
                Log.w(TAG, "无法获取 Application");
                return "1|6";
            }

            Uri uri = Uri.parse("content://" + AUTHORITY + "/dice");
            Cursor cursor = app.getContentResolver().query(uri, null, null, null, null);

            if (cursor != null) {
                try {
                    boolean enabled = true;
                    String value = "6";

                    while (cursor.moveToNext()) {
                        String key = cursor.getString(cursor.getColumnIndex("key"));
                        String val = cursor.getString(cursor.getColumnIndex("value"));
                        if ("enabled".equals(key)) {
                            enabled = "1".equals(val) || "true".equals(val);
                        } else if ("value".equals(key)) {
                            value = val;
                        }
                    }

                    String config = (enabled ? "1" : "0") + "|" + value;
                    Log.i(TAG, "ContentProvider 读取成功: " + config);
                    return config;
                } finally {
                    cursor.close();
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "ContentProvider 读取失败: " + t.getMessage());
        }
        return "1|6";
    }

    private Application getApplication() {
        try {
            Class<?> atClass = Class.forName("android.app.ActivityThread");
            java.lang.reflect.Method current = atClass.getDeclaredMethod("currentActivityThread");
            Object at = current.invoke(null);
            java.lang.reflect.Field appField = atClass.getDeclaredField("mInitialApplication");
            appField.setAccessible(true);
            return (Application) appField.get(at);
        } catch (Throwable t) {
            Log.e(TAG, "getApplication 反射失败", t);
            return null;
        }
    }
}
