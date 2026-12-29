package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.pm.ActivityInfo;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class AgvnOrientationTest {
    @Test
    public void withoutAChoiceThePhonesOwnRotationSettingCounts() throws IOException {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_FULL_USER, AgvnOrientation.request(AgvnOrientation.AUTO, ""));
        String manifest = read("src/main/AndroidManifest.xml");
        assertFalse("\"sensor\" turns a phone whose rotation is locked", manifest.contains("screenOrientation=\"sensor\""));
    }

    @Test
    public void theDirectionPickedIsTakenAgain() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, AgvnOrientation.request(AgvnOrientation.VERTICAL, ""));
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, AgvnOrientation.request(AgvnOrientation.HORIZONTAL, ""));
        assertEquals("locked lying down", ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
                AgvnOrientation.request(AgvnOrientation.AUTO, AgvnOrientation.HORIZONTAL));
        assertEquals("a direction goes before the lock", ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                AgvnOrientation.request(AgvnOrientation.VERTICAL, AgvnOrientation.HORIZONTAL));
    }

    /** Back in "Cài đặt" and "Điều khiển" goes to the library; only there it leaves the app. */
    @Test
    public void backGoesToTheLibraryFirst() throws IOException {
        String main = read("src/main/java/com/winlator/cmod/MainActivity.java");
        int back = main.indexOf("public void onBackPressed()"), library = main.indexOf("navigateToMainDestination(R.id.main_menu_shortcuts)", back);
        assertTrue(back > 0 && library > back && library < main.indexOf("        finish();\n", back));
    }

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
