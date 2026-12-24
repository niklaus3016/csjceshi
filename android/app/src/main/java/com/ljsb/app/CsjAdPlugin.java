package com.hxmj.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.bytedance.sdk.openadsdk.AdSlot;
import com.bytedance.sdk.openadsdk.TTAdConstant;
import com.bytedance.sdk.openadsdk.TTAdInteractionListener;
import com.bytedance.sdk.openadsdk.TTAdLoadType;
import com.bytedance.sdk.openadsdk.TTAdManager;
import com.bytedance.sdk.openadsdk.TTAdNative;
import com.bytedance.sdk.openadsdk.TTAdSdk;
import com.bytedance.sdk.openadsdk.TTAppDownloadListener;
import com.bytedance.sdk.openadsdk.TTFullScreenVideoAd;
import com.bytedance.sdk.openadsdk.TTRewardVideoAd;

@CapacitorPlugin(name = "CsjAd")
public class CsjAdPlugin extends Plugin {
    
    private static final String TAG = "CsjAdPlugin";
    private TTAdNative mTTAdNative;
    private TTRewardVideoAd mRewardVideoAd;
    private PluginCall pendingShowCall;
    private double mLastAdRealEcpm = 0.0;
    private long mLoadStartTime = 0;
    private String mCurrentAdId = "";
    private String mHitSlotId = "";
    private String mSdkName = "";
    
    private void sendDebugLog(String tag, String message) {
        Log.d(TAG, "[" + tag + "] " + message);
        JSObject logData = new JSObject();
        logData.put("tag", tag);
        logData.put("message", message);
        logData.put("timestamp", System.currentTimeMillis());
        notifyListeners("onCsjDebugLog", logData);
    }
    
    @PluginMethod
    public void loadRewardVideoAd(PluginCall call) {
        String adId = call.getString("adId");
        mCurrentAdId = adId;
        mLoadStartTime = System.currentTimeMillis();
        mLastAdRealEcpm = 0.0;
        mHitSlotId = "";
        mSdkName = "";
        
        sendDebugLog("LOAD", "开始加载广告: " + adId);
        
        if (adId == null || adId.isEmpty()) {
            call.reject("广告ID不能为空");
            return;
        }
        
        if (!TTAdSdk.isSdkReady()) {
            call.reject("穿山甲SDK未就绪");
            return;
        }
        
        Activity activity = getActivity();
        if (activity == null) {
            call.reject("Activity 为空");
            return;
        }
        
        activity.runOnUiThread(() -> {
            try {
                TTAdManager ttAdManager = TTAdSdk.getAdManager();
                mTTAdNative = ttAdManager.createAdNative(activity.getApplicationContext());
                
                String userId = call.getString("userId");
                String extraData = call.getString("extraData");
                
                AdSlot.Builder adSlotBuilder = new AdSlot.Builder()
                        .setCodeId(adId)
                        .setAdLoadType(TTAdLoadType.LOAD)
                        .setRewardAmount(1)
                        .setRewardName("金币")
                        .setOrientation(TTAdConstant.VERTICAL);
                
                if (userId != null && !userId.isEmpty()) {
                    adSlotBuilder.setUserID(userId);
                }
                
                if (extraData != null && !extraData.isEmpty()) {
                    try {
                        java.lang.reflect.Method setExtraMethod = AdSlot.Builder.class.getMethod("setExtra", String.class);
                        setExtraMethod.invoke(adSlotBuilder, extraData);
                        sendDebugLog("LOAD", "已设置extra透传参数");
                    } catch (NoSuchMethodException e1) {
                        try {
                            java.lang.reflect.Method setCustomDataMethod = AdSlot.Builder.class.getMethod("setCustomData", String.class);
                            setCustomDataMethod.invoke(adSlotBuilder, extraData);
                            sendDebugLog("LOAD", "已设置customData透传参数");
                        } catch (NoSuchMethodException e2) {
                            try {
                                java.lang.reflect.Method setExtraObjectMethod = AdSlot.Builder.class.getMethod("setExtraObject", String.class, Object.class);
                                setExtraObjectMethod.invoke(adSlotBuilder, "GroMore_EXTRA", extraData);
                                sendDebugLog("LOAD", "已设置extraObject透传参数");
                            } catch (NoSuchMethodException e3) {
                                try {
                                    Class<?> mediationAdSlotClass = Class.forName("com.bytedance.sdk.openadsdk.mediation.MediationAdSlot");
                                    Object mediationAdSlot = mediationAdSlotClass.getDeclaredConstructor().newInstance();
                                    
                                    try {
                                        Class<?> mediationConstantClass = Class.forName("com.bytedance.sdk.openadsdk.mediation.MediationConstant");
                                        Object keyGroMoreExtra = mediationConstantClass.getField("KEY_GroMore_EXTRA").get(null);
                                        java.lang.reflect.Method setExtraObjMethod = mediationAdSlotClass.getMethod("setExtraObject", String.class, Object.class);
                                        setExtraObjMethod.invoke(mediationAdSlot, keyGroMoreExtra, extraData);
                                        sendDebugLog("LOAD", "已设置GroMore服务端奖励透传参数");
                                    } catch (Exception e4) {
                                        sendDebugLog("LOAD", "SDK版本不支持MediationConstant.KEY_GroMore_EXTRA，跳过");
                                    }
                                    
                                    java.lang.reflect.Method setMediationAdSlotMethod = AdSlot.Builder.class.getMethod("setMediationAdSlot", mediationAdSlotClass);
                                    adSlotBuilder = (AdSlot.Builder) setMediationAdSlotMethod.invoke(adSlotBuilder, mediationAdSlot);
                                    
                                } catch (Exception e4) {
                                    sendDebugLog("LOAD", "SDK版本不支持透传参数，所有方法均失败");
                                }
                            }
                        }
                    }
                }

                try {
                    java.lang.reflect.Method setExtraObjectMethod = AdSlot.Builder.class.getMethod("setExtraObject", String.class, Object.class);
                    setExtraObjectMethod.invoke(adSlotBuilder, "show_adn_load_error_detail", true);
                    sendDebugLog("LOAD", "已开启ADN加载错误详情");
                } catch (Exception e) {
                    sendDebugLog("LOAD", "设置ADN错误详情失败: " + e.getMessage());
                }

                AdSlot adSlot = adSlotBuilder.build();
                
                mTTAdNative.loadRewardVideoAd(adSlot, new TTAdNative.RewardVideoAdListener() {
                    @Override
                    public void onError(int code, String message) {
                        sendDebugLog("ERROR", "广告加载失败: code=" + code + ", msg=" + message);
                        JSObject errorResult = new JSObject();
                        errorResult.put("error", message);
                        errorResult.put("code", code);
                        notifyListeners("onAdFailed", errorResult);
                    }
                    
                    @Override
                    public void onRewardVideoAdLoad(TTRewardVideoAd ad) {
                        sendDebugLog("SUCCESS", "广告加载成功: " + mCurrentAdId);
                        mRewardVideoAd = ad;
                        setupAdListener(ad);
                        notifyListeners("onAdLoaded", new JSObject());
                    }
                    
                    @Override
                    public void onRewardVideoCached() {
                    }
                    
                    @Override
                    public void onRewardVideoCached(TTRewardVideoAd ad) {
                        sendDebugLog("SUCCESS", "广告缓存成功: " + mCurrentAdId);
                        mRewardVideoAd = ad;
                        setupAdListener(ad);
                        notifyListeners("onVideoDownloadSuccess", new JSObject());
                    }
                });
                
                call.resolve();
                
            } catch (Exception e) {
                call.reject("加载广告异常: " + e.getMessage());
            }
        });
    }
    
    private void setupAdListener(TTRewardVideoAd ad) {
        if (ad == null) return;
        
        ad.setRewardAdInteractionListener(new TTRewardVideoAd.RewardAdInteractionListener() {
            @Override
            public void onAdShow() {
                sendDebugLog("AD", "广告开始展示");
                extractShowInfo(ad);
                notifyListeners("onAdShow", new JSObject());
            }
            
            @Override
            public void onAdVideoBarClick() {
                notifyListeners("onAdClick", new JSObject());
            }
            
            @Override
            public void onAdClose() {
                sendDebugLog("AD", "广告关闭");
                notifyListeners("onAdClose", new JSObject());
                
                if (pendingShowCall != null) {
                    JSObject result = new JSObject();
                    result.put("rewardVerify", false);
                    result.put("ecpm", mLastAdRealEcpm);
                    result.put("slotId", mHitSlotId);
                    result.put("adn", mSdkName);
                    pendingShowCall.resolve(result);
                    pendingShowCall = null;
                }
                
                mRewardVideoAd = null;
            }
            
            @Override
            public void onVideoComplete() {
            }
            
            @Override
            public void onVideoError() {
                notifyListeners("onVideoDownloadFailed", new JSObject());
            }
            
            @Override
            public void onRewardVerify(boolean rewardVerify, int rewardAmount, String rewardName, int errorCode, String errorMsg) {
            }
            
            @Override
            public void onRewardArrived(boolean isRewardValid, int rewardType, Bundle extraInfo) {
                sendDebugLog("REWARD", "获得奖励: isRewardValid=" + isRewardValid + ", ECPM=" + mLastAdRealEcpm);
                
                JSObject result = new JSObject();
                result.put("rewardVerify", isRewardValid);
                
                if (extraInfo != null) {
                    result.put("rewardAmount", extraInfo.getInt("reward_amount", 1));
                    result.put("rewardName", extraInfo.getString("reward_name", "金币"));
                }
                
                result.put("ecpm", mLastAdRealEcpm);
                result.put("slotId", mHitSlotId);
                result.put("adn", mSdkName);
                
                notifyListeners("onRewardVerify", result);
                
                if (pendingShowCall != null) {
                    pendingShowCall.resolve(result);
                    pendingShowCall = null;
                }
                
                mLastAdRealEcpm = 0.0;
                mHitSlotId = "";
                mSdkName = "";
            }
            
            @Override
            public void onSkippedVideo() {
            }
        });
        
        ad.setDownloadListener(new TTAppDownloadListener() {
            @Override
            public void onIdle() {}
            @Override
            public void onDownloadActive(long totalBytes, long currBytes, String fileName, String appName) {}
            @Override
            public void onDownloadPaused(long totalBytes, long currBytes, String fileName, String appName) {}
            @Override
            public void onDownloadFailed(long totalBytes, long currBytes, String fileName, String appName) {}
            @Override
            public void onDownloadFinished(long totalBytes, String fileName, String appName) {}
            @Override
            public void onInstalled(String fileName, String appName) {}
        });
    }
    
    private void extractShowInfo(TTRewardVideoAd ad) {
        try {
            Object mediationManager = ad.getClass().getMethod("getMediationManager").invoke(ad);
            if (mediationManager != null) {
                Object showEcpmObj = null;
                
                try {
                    showEcpmObj = mediationManager.getClass().getMethod("getShowEcpm").invoke(mediationManager);
                } catch (NoSuchMethodException e) {
                    try {
                        showEcpmObj = mediationManager.getClass().getMethod("getLoadEcpm").invoke(mediationManager);
                    } catch (NoSuchMethodException e2) {
                        try {
                            showEcpmObj = mediationManager.getClass().getMethod("getEcpm").invoke(mediationManager);
                        } catch (NoSuchMethodException e3) {
                            sendDebugLog("ECPM", "未找到ECPM相关方法");
                        }
                    }
                }
                
                if (showEcpmObj != null) {
                    try {
                        Object ecpmVal = showEcpmObj.getClass().getMethod("getEcpm").invoke(showEcpmObj);
                        if (ecpmVal != null) {
                            if (ecpmVal instanceof Double) {
                                mLastAdRealEcpm = (Double) ecpmVal;
                            } else if (ecpmVal instanceof Integer) {
                                mLastAdRealEcpm = ((Integer) ecpmVal).doubleValue();
                            } else if (ecpmVal instanceof Long) {
                                mLastAdRealEcpm = ((Long) ecpmVal).doubleValue();
                            } else if (ecpmVal instanceof Float) {
                                mLastAdRealEcpm = ((Float) ecpmVal).doubleValue();
                            } else {
                                mLastAdRealEcpm = Double.parseDouble(ecpmVal.toString());
                            }
                            mLastAdRealEcpm = mLastAdRealEcpm / 100.0;
                        }
                    } catch (Exception e) {
                        sendDebugLog("ECPM", "获取Ecpm值失败: " + e.getMessage());
                    }
                    
                    try {
                        Object sdkName = showEcpmObj.getClass().getMethod("getSdkName").invoke(showEcpmObj);
                        mSdkName = sdkName != null ? sdkName.toString() : "";
                    } catch (Exception e) {
                    }
                    
                    try {
                        Object slotId = showEcpmObj.getClass().getMethod("getSlotId").invoke(showEcpmObj);
                        mHitSlotId = slotId != null ? slotId.toString() : "";
                    } catch (Exception e) {
                    }
                }
            }
        } catch (Exception e) {
            sendDebugLog("ECPM", "获取展示信息失败: " + e.getMessage());
        }
        
        sendDebugLog("ECPM", "ECPM=" + mLastAdRealEcpm + ", slotId=" + mHitSlotId + ", adn=" + mSdkName);
    }
    
    @PluginMethod
    public void showRewardVideoAd(PluginCall call) {
        Activity activity = getActivity();
        if (activity == null) {
            call.reject("Activity 为空");
            return;
        }
        
        if (mRewardVideoAd == null) {
            call.reject("广告未加载");
            return;
        }
        
        activity.runOnUiThread(() -> {
            try {
                pendingShowCall = call;
                mRewardVideoAd.showRewardVideoAd(activity);
            } catch (Exception e) {
                call.reject("展示广告异常: " + e.getMessage());
                pendingShowCall = null;
                mRewardVideoAd = null;
            }
        });
    }
    
    @PluginMethod
    public void isReady(PluginCall call) {
        boolean ready = mRewardVideoAd != null;
        JSObject result = new JSObject();
        result.put("ready", ready);
        call.resolve(result);
    }
    
    @PluginMethod
    public void isSdkReady(PluginCall call) {
        boolean ready = TTAdSdk.isSdkReady();
        JSObject result = new JSObject();
        result.put("ready", ready);
        call.resolve(result);
    }

    // ==================== 商城页（SaaS 闭环电商）====================
    // 文档: https://www.csjplatform.com/supportcenter/28746
    // 激励视频商城 slot=105078489（浏览返金币）
    // 新插屏商城   slot=105088889（GroMore 瀑布流，不发奖励）
    // SaaS 闭环安卓端 SDK 默认接入，无需额外配置

    private static final String MALL_REWARD_SLOT_ID = "105078489";
    private static final String MALL_FULLSCREEN_SLOT_ID = "105088889";

    private TTRewardVideoAd mMallRewardAd;
    private TTFullScreenVideoAd mMallFullscreenAd;

    /**
     * SaaS 闭环诊断 — 输出 Zeus 插件框架状态
     * 判断 SaaS 模块是否下载/加载成功
     */
    @PluginMethod
    public void diagnoseSaas(PluginCall call) {
        JSObject r = doDiagnoseSaas();
        call.resolve(r);
    }

    private JSObject doDiagnoseSaas() {
        JSObject result = new JSObject();
        try {
            // 1. SDK 状态
            result.put("sdk_init_success", TTAdSdk.isInitSuccess());
            result.put("sdk_ready", TTAdSdk.isSdkReady());

            // 2. 拿 TTAdSdk 常量
            String livePlugin = reflectStaticField("com.bytedance.sdk.openadsdk.TTAdSdk", "LIVE_PLUGIN_PACKAGE_NAME");
            String builtInPlugin = reflectStaticField("com.bytedance.sdk.openadsdk.TTAdSdk", "BUILT_IN_PLUGIN_NAME");
            String adapterPlugin = reflectStaticField("com.bytedance.sdk.openadsdk.TTAdSdk", "PLUGIN_ADAPTER_PACKAGE_NAME");
            result.put("live_plugin_name", livePlugin);
            result.put("builtin_plugin_name", builtInPlugin);
            result.put("adapter_plugin_name", adapterPlugin);

            // 3. Zeus 状态
            Object hasInit = reflectStaticMethod("com.bytedance.pangle.Zeus", "hasInit");
            result.put("zeus_has_init", hasInit);

            // 4. 插件安装/加载状态
            if (livePlugin != null && !livePlugin.isEmpty()) {
                result.put("live_installed", reflectStaticMethodWithArg(
                    "com.bytedance.pangle.Zeus", "isPluginInstalled",
                    new Class[]{String.class}, new Object[]{livePlugin}));
                result.put("live_loaded", reflectStaticMethodWithArg(
                    "com.bytedance.pangle.Zeus", "isPluginLoaded",
                    new Class[]{String.class}, new Object[]{livePlugin}));
                result.put("live_version", reflectStaticMethodWithArg(
                    "com.bytedance.pangle.Zeus", "getInstalledPluginVersion",
                    new Class[]{String.class}, new Object[]{livePlugin}));
            }
            if (builtInPlugin != null && !builtInPlugin.isEmpty()) {
                result.put("builtin_installed", reflectStaticMethodWithArg(
                    "com.bytedance.pangle.Zeus", "isPluginInstalled",
                    new Class[]{String.class}, new Object[]{builtInPlugin}));
                result.put("builtin_loaded", reflectStaticMethodWithArg(
                    "com.bytedance.pangle.Zeus", "isPluginLoaded",
                    new Class[]{String.class}, new Object[]{builtInPlugin}));
                result.put("builtin_version", reflectStaticMethodWithArg(
                    "com.bytedance.pangle.Zeus", "getInstalledPluginVersion",
                    new Class[]{String.class}, new Object[]{builtInPlugin}));
            }

            // 5. 网络状态（SaaS 默认仅 Wi-Fi 下载）
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                getContext().getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                android.net.NetworkInfo wifi = cm.getNetworkInfo(android.net.ConnectivityManager.TYPE_WIFI);
                android.net.NetworkInfo mobile = cm.getNetworkInfo(android.net.ConnectivityManager.TYPE_MOBILE);
                result.put("wifi_connected", wifi != null && wifi.isConnected());
                result.put("mobile_connected", mobile != null && mobile.isConnected());
            }

            // 6. TTAdManager plugin version
            try {
                result.put("ad_plugin_version", TTAdSdk.getAdManager().getPluginVersion());
            } catch (Exception ignored) {}

            Log.i(TAG, "[SAAS_DIAG] " + result.toString());
            sendDebugLog("SAAS_DIAG", result.toString());  // 同步到前端 console，便于远程查看
        } catch (Exception e) {
            result.put("error", e.getMessage());
            Log.e(TAG, "[SAAS_DIAG] 诊断失败", e);
        }
        return result;
    }

    private String reflectStaticField(String cls, String field) {
        try {
            Class<?> c = Class.forName(cls);
            java.lang.reflect.Field f = c.getDeclaredField(field);
            f.setAccessible(true);
            Object v = f.get(null);
            return v == null ? null : v.toString();
        } catch (Exception e) {
            return "ERR:" + e.getMessage();
        }
    }

    private Object reflectStaticMethod(String cls, String method) {
        try {
            Class<?> c = Class.forName(cls);
            java.lang.reflect.Method m = c.getDeclaredMethod(method);
            m.setAccessible(true);
            return m.invoke(null);
        } catch (Exception e) {
            return "ERR:" + e.getMessage();
        }
    }

    private Object reflectStaticMethodWithArg(String cls, String method, Class<?>[] types, Object[] args) {
        try {
            Class<?> c = Class.forName(cls);
            java.lang.reflect.Method m = c.getDeclaredMethod(method, types);
            m.setAccessible(true);
            return m.invoke(null, args);
        } catch (Exception e) {
            return "ERR:" + e.getMessage();
        }
    }


    /**
     * 激励视频商城：用户先看一段激励视频，看完后进入商城落地页（SaaS 闭环），
     * 浏览商城时长达到 rewardDuration 秒后再发 rewardGold 金币。
     * 参数：userId(可选)、rewardGold(默认100)、rewardDuration(默认30秒)
     */
    @PluginMethod
    public void openMallWithReward(PluginCall call) {
        String userId = call.getString("userId");
        int rewardGold = call.getInt("rewardGold", 100);
        int rewardDuration = call.getInt("rewardDuration", 30);
        // 可选：前端传入 slotId 用于多广告位测试，默认用激励视频商城 slot
        String slotIdParam = call.getString("slotId");
        final String slotId = (slotIdParam == null || slotIdParam.isEmpty()) ? MALL_REWARD_SLOT_ID : slotIdParam;

        if (!TTAdSdk.isSdkReady()) {
            call.reject("穿山甲SDK未就绪");
            return;
        }
        Activity activity = getActivity();
        if (activity == null) {
            call.reject("Activity 为空");
            return;
        }

        sendDebugLog("MALL_REWARD", "加载激励视频商城 slot=" + slotId + ", gold=" + rewardGold + ", duration=" + rewardDuration);

        activity.runOnUiThread(() -> {
            try {
                doDiagnoseSaas();  // 加载前输出 SaaS 诊断
                TTAdNative adNative = TTAdSdk.getAdManager().createAdNative(activity.getApplicationContext());

                AdSlot.Builder builder = new AdSlot.Builder()
                        .setCodeId(slotId)
                        .setAdLoadType(TTAdLoadType.LOAD)
                        .setRewardAmount(rewardGold)
                        .setRewardName("金币")
                        .setOrientation(TTAdConstant.VERTICAL);

                if (userId != null && !userId.isEmpty()) {
                    builder.setUserID(userId);
                }

                // 商城页浏览返金币参数：通过 setUserData 传 JSON 字符串
                // 格式：[{"name":"ec_reward_gold","value":"100"},{"name":"ec_reward_duration","value":"30"}]
                // 注意：value 必须是字符串（参考 CSJ demo ListMallFragment），数字会导致 40001 pb 错误
                String userData = "[{\"name\":\"ec_reward_gold\",\"value\":\"" + rewardGold + "\"},"
                        + "{\"name\":\"ec_reward_duration\",\"value\":\"" + rewardDuration + "\"}]";
                try {
                    java.lang.reflect.Method m = AdSlot.Builder.class.getMethod("setUserData", String.class);
                    m.invoke(builder, userData);
                    sendDebugLog("MALL_REWARD", "已设置 ec_reward 参数: " + userData);
                } catch (Exception e) {
                    sendDebugLog("MALL_REWARD", "setUserData 反射失败: " + e.getMessage());
                }

                AdSlot adSlot = builder.build();

                adNative.loadRewardVideoAd(adSlot, new TTAdNative.RewardVideoAdListener() {
                    @Override
                    public void onError(int code, String message) {
                        sendDebugLog("MALL_REWARD", "加载失败 code=" + code + " msg=" + message);
                        call.reject("商城加载失败: " + message + " (code=" + code + ")");
                    }

                    @Override
                    public void onRewardVideoAdLoad(TTRewardVideoAd ad) {
                        mMallRewardAd = ad;
                    }

                    @Override
                    public void onRewardVideoCached() {}

                    @Override
                    public void onRewardVideoCached(TTRewardVideoAd ad) {
                        mMallRewardAd = ad;
                        sendDebugLog("MALL_REWARD", "缓存成功，准备展示");
                        setupMallRewardListener(ad, call);
                        ad.showRewardVideoAd(activity);
                        // 注意：不在这里 resolve，等 onAdClose 才 resolve，把奖励结果带回去
                    }
                });
            } catch (Exception e) {
                sendDebugLog("MALL_REWARD", "加载异常: " + e.getMessage());
                call.reject("加载异常: " + e.getMessage());
            }
        });
    }

    private void setupMallRewardListener(TTRewardVideoAd ad, PluginCall call) {
        final boolean[] resolved = {false};
        ad.setRewardAdInteractionListener(new TTRewardVideoAd.RewardAdInteractionListener() {
            @Override public void onAdShow() {
                sendDebugLog("MALL_REWARD", "广告展示");
                extractShowInfo(ad);  // 输出实际命中的 ECPM/ADN/slotId（对比兜底 vs 竞价）
                notifyListeners("onMallShow", new JSObject());
            }
            @Override public void onAdVideoBarClick() {
                notifyListeners("onMallClick", new JSObject());
            }
            @Override public void onAdClose() {
                sendDebugLog("MALL_REWARD", "广告关闭");
                notifyListeners("onMallClose", new JSObject());
                if (!resolved[0]) {
                    JSObject r = new JSObject();
                    r.put("closed", true);
                    call.resolve(r);
                    resolved[0] = true;
                }
                mMallRewardAd = null;
            }
            @Override public void onVideoComplete() {}
            @Override public void onVideoError() {
                notifyListeners("onVideoDownloadFailed", new JSObject());
            }
            @Override public void onRewardVerify(boolean rewardVerify, int rewardAmount, String rewardName, int errorCode, String errorMsg) {}
            @Override public void onRewardArrived(boolean isRewardValid, int rewardType, Bundle extraInfo) {
                int amount = extraInfo != null ? extraInfo.getInt("reward_amount", 0) : 0;
                sendDebugLog("MALL_REWARD", "奖励到达 valid=" + isRewardValid + ", type=" + rewardType + ", amount=" + amount);
                JSObject r = new JSObject();
                r.put("rewardVerify", isRewardValid);
                r.put("rewardType", rewardType);
                if (extraInfo != null) {
                    r.put("rewardAmount", extraInfo.getInt("reward_amount", 0));
                    r.put("rewardName", extraInfo.getString("reward_name", "金币"));
                }
                notifyListeners("onMallReward", r);
                if (!resolved[0]) {
                    call.resolve(r);
                    resolved[0] = true;
                }
            }
            @Override public void onSkippedVideo() {}
        });
    }

    /**
     * 新插屏商城：直接全屏打开商城落地页（SaaS 闭环），不发奖励。
     */
    @PluginMethod
    public void openMallNoReward(PluginCall call) {
        if (!TTAdSdk.isSdkReady()) {
            call.reject("穿山甲SDK未就绪");
            return;
        }
        Activity activity = getActivity();
        if (activity == null) {
            call.reject("Activity 为空");
            return;
        }

        sendDebugLog("MALL_FULL", "加载插屏商城 slot=" + MALL_FULLSCREEN_SLOT_ID);

        activity.runOnUiThread(() -> {
            try {
                doDiagnoseSaas();  // 加载前输出 SaaS 诊断
                TTAdNative adNative = TTAdSdk.getAdManager().createAdNative(activity.getApplicationContext());

                AdSlot adSlot = new AdSlot.Builder()
                        .setCodeId(MALL_FULLSCREEN_SLOT_ID)
                        .setAdLoadType(TTAdLoadType.LOAD)
                        .setOrientation(TTAdConstant.VERTICAL)
                        .build();

                adNative.loadFullScreenVideoAd(adSlot, new TTAdNative.FullScreenVideoAdListener() {
                    @Override
                    public void onError(int code, String message) {
                        sendDebugLog("MALL_FULL", "加载失败 code=" + code + " msg=" + message);
                        call.reject("商城加载失败: " + message + " (code=" + code + ")");
                    }

                    @Override
                    public void onFullScreenVideoAdLoad(TTFullScreenVideoAd ad) {
                        mMallFullscreenAd = ad;
                    }

                    @Override
                    public void onFullScreenVideoCached() {}

                    @Override
                    public void onFullScreenVideoCached(TTFullScreenVideoAd ad) {
                        mMallFullscreenAd = ad;
                        sendDebugLog("MALL_FULL", "缓存成功，准备展示");

                        final boolean[] resolved = {false};
                        ad.setFullScreenVideoAdInteractionListener(new TTFullScreenVideoAd.FullScreenVideoAdInteractionListener() {
                            @Override public void onAdShow() {
                                sendDebugLog("MALL_FULL", "商城页展示");
                                notifyListeners("onMallShow", new JSObject());
                            }
                            @Override public void onAdVideoBarClick() {
                                notifyListeners("onMallClick", new JSObject());
                            }
                            @Override public void onAdClose() {
                                sendDebugLog("MALL_FULL", "商城页关闭");
                                notifyListeners("onMallClose", new JSObject());
                                if (!resolved[0]) {
                                    JSObject r = new JSObject();
                                    r.put("closed", true);
                                    call.resolve(r);
                                    resolved[0] = true;
                                }
                                mMallFullscreenAd = null;
                            }
                            @Override public void onVideoComplete() {}
                            @Override public void onSkippedVideo() {}
                        });

                        ad.showFullScreenVideoAd(activity);
                    }
                });
            } catch (Exception e) {
                sendDebugLog("MALL_FULL", "加载异常: " + e.getMessage());
                call.reject("加载异常: " + e.getMessage());
            }
        });
    }

    /**
     * 外部浏览器打开链接（CPS 推广链接等）：Intent 拉起系统浏览器，
     * 由浏览器转拉抖音 App；WebView 内直接跳转会拦截 deeplink。
     */
    @PluginMethod
    public void openExternalUrl(PluginCall call) {
        String url = call.getString("url");
        if (url == null || url.isEmpty()) {
            call.reject("url 不能为空");
            return;
        }
        Activity activity = getActivity();
        if (activity == null) {
            call.reject("Activity 为空");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("打开失败: " + e.getMessage());
        }
    }
}
