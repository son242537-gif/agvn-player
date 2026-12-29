/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Html;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.core.FileUtils;

import java.io.File;

/**
 * "Giấy phép mã nguồn mở": the app's GNU GPL 3 notice, upstream MIT notice and third-party list from
 * assets/agvn/licenses.html (licenses-en.html etc. in the app's other languages; the license texts stay as written),
 * then the full GPL text (assets/agvn/gpl-3.0.txt), which GPL requires to be given along,
 * then Ren'Py's LICENSE.txt with the libraries in librenpython.so (assets/agvn/renpy-license.txt, app/agvn-renpy.gradle),
 * then mkxp-z and the libraries in libmkxp-z.so (assets/agvn/mkxp-z-license.txt, scripts/agvn/mkxp-z/licenses.sh),
 * with the Rubies of libmkxp-z-19.so and libmkxp-z-18.so (assets/agvn/mkxp-z-ruby-*-license.txt),
 * then Godot and the libraries in libgodot_android.so (assets/agvn/godot-license.txt, scripts/agvn/godot/build-godot.sh),
 * then 7-Zip's license with the unRAR restriction and the GNU LGPL 2.1 (assets/agvn/7zip-license.txt,
 * scripts/agvn/7zip/build-7zz.sh).
 */
public class LicensesActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics());
        TextView text = new TextView(this);
        text.setPadding(pad, pad, pad, pad);
        text.setTextColor(Color.parseColor("#E6E6EA"));
        text.setTextIsSelectable(true);
        String html = page();
        String gpl = FileUtils.readString(this, "agvn/gpl-3.0.txt");
        String renpy = FileUtils.readString(this, "agvn/renpy-license.txt");
        // Ren'Py 7.8.7 (librenpython7.so, for Ren'Py 6 and 7 games): its own LICENSE.txt, under its name
        String renpy7 = FileUtils.readString(this, "agvn/renpy7-license.txt");
        if (renpy != null && renpy7 != null && !renpy7.isEmpty()) renpy += "\n\nRen'Py 7.8.7 (Python 2.7)\n\n" + renpy7;
        // Ren'Py 8.6.2's, once its part is on the phone (AgvnRenpy86)
        String renpy86 = FileUtils.readString(new File(getFilesDir(), AgvnRenpyFiles.dir(AgvnRenpy86.ENGINE) + "/LICENSE.txt"));
        if (renpy != null && !renpy86.isEmpty()) renpy += "\n\n" + AgvnParts.RENPY86.name(this) + "\n\n" + renpy86;
        String mkxpz = FileUtils.readString(this, "agvn/mkxp-z-license.txt");
        // the Rubies of libmkxp-z-19.so and libmkxp-z-18.so (scripts/agvn/mkxp-z/old-ruby/licenses-old-ruby.sh)
        for (String ruby : new String[]{"1.9", "1.8"}) {
            String old = FileUtils.readString(this, "agvn/mkxp-z-ruby-" + ruby + "-license.txt");
            if (mkxpz != null && old != null && !old.isEmpty()) mkxpz += "\n\n" + old;
        }
        // EasyRPG Player and the libraries in libeasyrpg.so (scripts/agvn/easyrpg/licenses.sh), after mkxp-z's
        String easyRpg = FileUtils.readString(this, "agvn/easyrpg-license.txt");
        if (mkxpz != null && easyRpg != null && !easyRpg.isEmpty()) mkxpz += "\n\n" + easyRpg;
        // the KiriKiri engine and the libraries in libkrkr2yuri.so (scripts/agvn/kirikiri/licenses.sh), after EasyRPG's
        String krkr2 = FileUtils.readString(this, "agvn/krkr2-license.txt");
        if (mkxpz != null && krkr2 != null && !krkr2.isEmpty()) mkxpz += "\n\n" + krkr2;
        String godot = FileUtils.readString(this, "agvn/godot-license.txt");
        String sevenZip = FileUtils.readString(this, "agvn/7zip-license.txt");
        text.setText(TextUtils.concat(Html.fromHtml(html != null ? html : "", Html.FROM_HTML_MODE_LEGACY), "\n",
                gpl != null ? gpl : "", "\n\n", renpy != null ? renpy : "", "\n\n", mkxpz != null ? mkxpz : "", "\n\n",
                godot != null ? godot : "", "\n\n", sevenZip != null ? sevenZip : ""));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#15171C"));
        scroll.addView(text);
        setContentView(scroll);
    }

    /** licenses.html in the app's language: licenses-&lt;lang&gt;.html, else the Vietnamese page. */
    private String page() {
        String lang = AgvnLanguage.textLanguage(this);
        String html = lang.equals(AgvnLanguage.VIETNAMESE) ? ""
                : FileUtils.readString(this, "agvn/licenses-" + lang + ".html");
        return html.isEmpty() ? FileUtils.readString(this, "agvn/licenses.html") : html;
    }
}
