/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;

import java.net.InetAddress;
import java.util.List;

/**
 * The DNS server Wine is told of as a game starts (ANDROID_RESOLV_DNS). The launcher took the first of the active
 * network's and closed the app when there was none: a network with no DNS server (some VPNs and hotspots), or one
 * that went away between asking for it and asking for its servers. Winlator-Ludashi fixed it after AGVN branched off
 * (3b05b1e, 26/11/2026, read 15/12/2026); this is the same care, in AGVN's own words. Never throws.
 */
public final class AgvnDns {
    private AgvnDns() {}

    /** The active network's first DNS server, or {@code fallback}. */
    public static String first(ConnectivityManager manager, String fallback) {
        try {
            Network network = manager == null ? null : manager.getActiveNetwork();
            LinkProperties properties = network == null ? null : manager.getLinkProperties(network);
            return pick(properties == null ? null : properties.getDnsServers(), fallback);
        } catch (RuntimeException e) { // a phone that refuses the question
            return fallback;
        }
    }

    /** Pure: the first server's address without a host name ("/8.8.8.8" is "8.8.8.8"), or {@code fallback}. */
    static String pick(List<InetAddress> servers, String fallback) {
        if (servers == null || servers.isEmpty() || servers.get(0) == null) return fallback;
        String address = servers.get(0).getHostAddress();
        return address == null || address.isEmpty() ? fallback : address;
    }
}
