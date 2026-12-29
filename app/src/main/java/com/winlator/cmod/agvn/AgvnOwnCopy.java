/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.IOException;
import java.util.List;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * The Protons a player adds by hand (core/ProtonPackageManager) lie in another person's repository, whose account was
 * renamed once already; one day they may be gone. A file of the same name on this repository's own release, next to the
 * app's other parts ({@link AgvnParts#TAG}), is taken first. Where there is none, the request goes where it always
 * went, so the files can be put there at any time and no new version of the app is needed. ProtonPackageManager checks
 * what comes, from either place, against the same size and SHA-256.
 */
public final class AgvnOwnCopy implements Interceptor {
    @Override
    public Response intercept(Chain chain) throws IOException {
        Request asked = chain.request();
        List<String> path = asked.url().pathSegments();
        Response own = chain.proceed(asked.newBuilder().url(AgvnParts.address(path.get(path.size() - 1))).build());
        if (own.isSuccessful()) return own;
        own.close();
        return chain.proceed(asked);
    }
}
