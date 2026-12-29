package com.winlator.cmod.agvn;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** The graphics settings offer only what the chosen parts know. */
public class AgvnGraphicsChoicesTest {
    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File("src/main/java/com/winlator/cmod/" + path).toPath()),
                StandardCharsets.UTF_8);
    }

    @Test
    public void dxvk1ReadsNoConfig() { // the strings of the app's own four packages: only 2.3.1 names DXVK_CONFIG
        assertFalse(AgvnDxvkPick.readsConfig("1.10.3"));
        assertFalse(AgvnDxvkPick.readsConfig("1.10.3-arm64ec-async"));
        assertFalse(AgvnDxvkPick.readsConfig("1.9.4"));
        assertTrue(AgvnDxvkPick.readsConfig("2.3.1"));
        assertTrue(AgvnDxvkPick.readsConfig("2.3.1-arm64ec-gplasync"));
        assertTrue(AgvnDxvkPick.readsConfig("v2.7.1-1-arm64ec"));
        assertTrue("may read it", AgvnDxvkPick.readsConfig("1.11.1-sarek"));
        assertTrue(AgvnDxvkPick.readsConfig("my-build"));
        assertTrue(AgvnDxvkPick.readsConfig(null));
    }

    @Test
    public void theFrameLatencyRowIsOnlyThereForADxvkThatReadsIt() throws Exception {
        for (String screen : new String[]{"ui/shortcut/ShortcutEditorV2.kt", "ui/container/ContainerEditorV2.kt"}) {
            String text = source(screen);
            int row = text.indexOf("_max_frame_latency)");
            assertTrue(screen, row > 0);
            assertTrue(screen, text.substring(row - 300, row).contains("AgvnDxvkPick.readsConfig(s.dxvkVersion)"));
        }
    }

    @Test
    public void everyScreenOffersTheMemoryTypesTheWrapperKnows() throws Exception {
        String known = "\"auto\", \"dmabuf\", \"ahb\", \"opaque\"";
        for (String screen : new String[]{"ui/shortcut/ShortcutEditorV2.kt", "ui/container/ContainerEditorV2.kt",
                "ui/container/ContainerRuntimePane.kt", "ui/container/ContainerSectionComposeHost.kt"}) {
            String text = source(screen);
            int row = text.indexOf("_resource_type)");
            assertTrue(screen, row > 0);
            assertTrue(screen, text.substring(row, text.indexOf('\n', row)).contains(known));
        }
    }
}
