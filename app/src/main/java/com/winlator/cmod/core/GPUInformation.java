package com.winlator.cmod.core;

import android.content.Context;

public abstract class GPUInformation {

    public static boolean isAdrenoGPU(Context context) {
        return getRenderer(null, context).toLowerCase().contains("adreno");
    }

    public static boolean isDriverSupported(String driverName, Context context) {
        // AGVN: a driver the app downloads for this kind of GPU (Mali) is asked itself
        if (!isAdrenoGPU(context) && !driverName.equals("System") && !com.winlator.cmod.agvn.AgvnDriverParts.isPart(driverName))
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
