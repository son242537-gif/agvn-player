/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** An MV/MZ game with a file its download left empty or zeroed is told before its page goes black (01/12/2026). */
public class AgvnHtmlBrokenTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File write(String path, String text) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        return f;
    }

    private File mv() throws Exception {
        for (String js : new String[]{"libs/pixi.js", "rpg_core.js", "rpg_managers.js", "plugins.js", "main.js"}) {
            write("js/" + js, "// " + js);
        }
        write("data/System.json", "{}");
        return write("index.html", "<html><body>\n"
                + "<script type=\"text/javascript\" src=\"js/libs/pixi.js\"></script>\n"
                + "<script src='js/rpg_core.js?v=2'></script><SCRIPT SRC=\"js/rpg_managers.js\"></SCRIPT>\n"
                + "<script src=\"https://cdn.example/x.js\"></script><script>var inline = 1;</script>\n"
                + "<script type=\"text/javascript\" src=\"js/plugins.js\"></script><script src=\"js/main.js\"></script>");
    }

    @Test
    public void aWholeGameIsNotStopped() throws Exception {
        File index = mv();
        assertNull(AgvnHtmlBroken.find(tmp.getRoot(), index));
        // the phone keeps names as they are; the page asks for another spelling and the app finds the file
        new File(tmp.getRoot(), "js/rpg_core.js").renameTo(new File(tmp.getRoot(), "js/RPG_Core.js"));
        assertNull(AgvnHtmlBroken.find(tmp.getRoot(), index));
    }

    @Test
    public void theFirstBrokenFileIsNamed() throws Exception {
        File index = mv();
        write("js/rpg_managers.js", "");
        assertEquals("an empty script", "js/rpg_managers.js", AgvnHtmlBroken.find(tmp.getRoot(), index));
        write("js/rpg_managers.js", "// whole again");
        Files.write(new File(tmp.getRoot(), "js/plugins.js").toPath(), new byte[9000]);
        assertEquals("zero bytes where a download never wrote", "js/plugins.js",
                AgvnHtmlBroken.find(tmp.getRoot(), index));
        write("js/plugins.js", "var $plugins = [];");
        new File(tmp.getRoot(), "data/System.json").delete();
        assertEquals("data/System.json", AgvnHtmlBroken.find(tmp.getRoot(), index));
        write("data/System.json", "{}");
        new File(tmp.getRoot(), "js/libs/pixi.js").delete();
        assertEquals("a script the page names and the folder lacks", "js/libs/pixi.js",
                AgvnHtmlBroken.find(tmp.getRoot(), index));
    }

    @Test
    public void mzNamesItsScriptsInMainJs() throws Exception {
        write("data/System.json", "{}");
        write("js/rmmz_core.js", "// core");
        write("js/libs/pixi.js", "// pixi");
        write("js/main.js", "const scriptUrls = [\n    \"js/libs/pixi.js\",\n    \"js/rmmz_core.js\",\n"
                + "    // \"js/libs/old.js\",\n    /* \"js/libs/older.js\", */\n"
                + "    \"js/rmmz_managers.js\",\n];\nconst effekseerWasmUrl = \"js/libs/effekseer.wasm\";");
        File index = write("index.html", "<!-- <script src=\"js/debug.js\"></script> -->\n"
                + "<script type=\"text/javascript\" src=\"js/main.js\"></script>");
        assertEquals("js/rmmz_managers.js", AgvnHtmlBroken.find(tmp.getRoot(), index));
        write("js/rmmz_managers.js", "// managers");
        assertNull("the .wasm is not a script: left to the page", AgvnHtmlBroken.find(tmp.getRoot(), index));
    }
}
