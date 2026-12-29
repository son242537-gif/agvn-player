package com.winlator.cmod.core;

import android.content.Context;

public abstract class GPUInformation {

    public static boolean isAdrenoGPU(Context context) {
        return getRenderer(null, context).toLowerCase().contains("adreno");
    }

    public static boolean isDriverSupported(String driverName, Context context) {
        if (!isAdrenoGPU(context) && !driverName.equals("System"))
            return false;

        String renderer = getRenderer(driverName, context);

        return !renderer.toLowerCase().contains("unknown");
    }
    // AGVN: one at a time, as they share vulkan.c's instance and library: the HUD asks while a game starts
    public native static synchronized String getVulkanVersion(String driverName, Context context);
    public native static synchronized int getVendorID(String driverName, Context context);
    public native static synchronized String getRenderer(String driverName, Context context);
    public native static synchronized String[] enumerateExtensions(String driverName, Context context);

    static {
        System.loadLibrary("winlator");
    }
}
