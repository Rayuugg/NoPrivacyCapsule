package com.custom.noprivacycapsule;

import android.view.View;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final Set<String> TARGET_VIEW_NAMES = new HashSet<>(Arrays.asList(
            "privacy_container",
            "prompt_container",
            "privacy_chip",
            "miui_privacy_chip",
            "status_bar_privacy_container"
    ));

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"com.android.systemui".equals(lpparam.packageName)) {
            return;
        }

        // 1. 无条件拦截 MIUI 隐私胶囊控制器
        String[] miuiControllers = {
            "com.android.systemui.statusbar.privacy.MiuiPrivacyPromptController",
            "com.android.systemui.statusbar.privacy.PrivacyPromptController",
            "com.miui.systemui.statusbar.privacy.PrivacyPromptController",
            "com.android.systemui.statusbar.privacy.MiuiPrivacyControllerImpl"
        };

        for (String className : miuiControllers) {
            Class<?> clazz = XposedHelpers.findClassIfExists(className, lpparam.classLoader);
            if (clazz != null) {
                XposedBridge.hookAllMethods(clazz, "updatePrompt", XC_MethodReplacement.DO_NOTHING);
                XposedBridge.hookAllMethods(clazz, "setPromptInfo", XC_MethodReplacement.DO_NOTHING);
                XposedBridge.hookAllMethods(clazz, "showPrompt", XC_MethodReplacement.DO_NOTHING);
                XposedBridge.hookAllMethods(clazz, "updatePrivacyChip", XC_MethodReplacement.DO_NOTHING);
            }
        }

        // 2. 无条件拦截 AOSP 原生隐私指示器
        String[] aospControllers = {
            "com.android.systemui.privacy.HeaderPrivacyIconsController",
            "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl"
        };
        for (String className : aospControllers) {
            Class<?> clazz = XposedHelpers.findClassIfExists(className, lpparam.classLoader);
            if (clazz != null) {
                XposedBridge.hookAllMethods(clazz, "updatePrivacyIconSlots", XC_MethodReplacement.DO_NOTHING);
                XposedBridge.hookAllMethods(clazz, "setChipVisibility", XC_MethodReplacement.DO_NOTHING);
            }
        }

        // 3. 视图层强制屏蔽：只要状态栏隐私胶囊容器试图设为 VISIBLE 或 INVISIBLE，一律改写为 GONE
        XposedHelpers.findAndHookMethod(View.class, "setVisibility", int.class, new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                int visibility = (int) param.args[0];
                if (visibility == View.GONE) return;

                View view = (View) param.thisObject;
                int id = view.getId();
                if (id == View.NO_ID) return;

                try {
                    String entryName = view.getResources().getResourceEntryName(id);
                    if (TARGET_VIEW_NAMES.contains(entryName)) {
                        param.args[0] = View.GONE;
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }
}
