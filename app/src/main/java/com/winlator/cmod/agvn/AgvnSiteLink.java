/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.URLSpan;
import android.widget.TextView;

/**
 * "agvn.io" that opens the site's help page in the phone's browser. The project's rules allow the link in two places, the
 * About screen and after a log was sent (CLAUDE.md, hard rule 3): a player who was stuck there read the name and had
 * nothing to tap. Nowhere else.
 */
final class AgvnSiteLink {
    static final String SITE = "agvn.io", HELP = "https://agvn.io/huong-dan";

    private AgvnSiteLink() {}

    /** Shows {@code text} in {@code view}, its "agvn.io" to be tapped. A phone without a browser does nothing (URLSpan). */
    static void set(TextView view, String text) {
        SpannableString s = new SpannableString(text);
        int at = text.indexOf(SITE);
        if (at >= 0) s.setSpan(new URLSpan(HELP), at, at + SITE.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(s);
        view.setMovementMethod(LinkMovementMethod.getInstance());
    }
}
