/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Nothing in the app's sources writes through a link of {@link AgvnWineLinks} into Wine's own file. */
public class AgvnWineLinksWritersTest {
    private static final File CODE = new File("src/main/java/com/winlator/cmod");

    /** Whoever opens a file of the environment for writing takes the link away first, or never meets one. */
    @Test
    public void everyWriterIsKnown() throws IOException {
        assertGuarded("core/FileUtils.java", "public static boolean write(File", "AgvnWineLinks.free(file)", "new FileOutputStream(file)");
        assertGuarded("core/FileUtils.java", "public static boolean copy(File srcFile, File dstFile, Callback", "AgvnWineLinks.leave(srcFile, dstFile)", "new FileOutputStream(dstFile)");
        assertGuarded("core/FileUtils.java", "public static boolean copy(Context context, Object src", "AgvnWineLinks.leave(sourceFile, dstFile)", "new FileOutputStream(dstFile)");
        assertGuarded("core/TarCompressorUtils.java", "public static void unpack(", "AgvnWineLinks.free(file)", "new FileOutputStream(file)");
        assertGuarded("core/TarCompressorUtils.java", "public static boolean extractTar(", "AgvnWineLinks.free(file)", "new FileOutputStream(file)");
        assertGuarded("core/WinlatorFilesProvider.java", "openDocument(", "AgvnWineLinks.own(file)", "ParcelFileDescriptor.open(");
        assertGuarded("agvn/AgvnDxvkKeyedMutex.java", "static String set(File dll", "AgvnWineLinks.own(dll)", "new RandomAccessFile(dll, \"rw\")");
        // a new class that opens a file of windows\ itself has to be looked at: these were, on 29/12/2026
        Pattern names = Pattern.compile("system32|syswow64|drive_c/windows");
        try (Stream<Path> all = Files.walk(CODE.toPath())) {
            String found = all.filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".kt"))
                    .filter(p -> names.matcher(source(p)).find()).map(p -> p.getFileName().toString()).sorted()
                    .collect(Collectors.joining(" "));
            assertEquals("AgvnDirectAudio.java AgvnDwriteFonts.java AgvnDxvkKeyedMutex.java AgvnDxvkSet.java AgvnMfFileUrl.java"
                    + " AgvnMidiBank.java AgvnRawMouse.java AgvnSharedGpu.java AgvnStarter.java AgvnWineLinks.java ContainerManager.java"
                    + " ContentsManager.java D7VKManager.java GuestProgramLauncherComponent.java WineUtils.java"
                    + " XServerDisplayActivity.java", found);
        }
    }

    private static void assertGuarded(String file, String method, String guard, String write) {
        String s = source(new File(CODE, file).toPath());
        int from = s.indexOf(method), at = s.indexOf(guard, from), opened = s.indexOf(write, from);
        assertTrue(file + ": " + method, from >= 0 && at > from && at < opened);
    }

    private static String source(Path p) {
        try {
            return new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** The library and this class name the same files. */
    @Test
    public void theLibraryLooksForTheSamePlace() {
        String c = source(new File("src/main/cpp/agvn/wine-links.c").toPath());
        Matcher m = Pattern.compile("dir\\[] = \"([^\"]+)\", end\\[] = \"([^\"]+)\"").matcher(c);
        assertTrue(m.find());
        assertEquals("/lib/wine/", m.group(1));
        assertEquals("-windows", m.group(2));
    }
}
