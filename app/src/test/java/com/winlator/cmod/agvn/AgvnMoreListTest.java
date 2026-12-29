/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.Resources;

import com.winlator.cmod.R;
import com.winlator.cmod.contentdialog.RepositoryManagerDialog;
import com.winlator.cmod.contents.RemoteDriverCatalog;
import com.winlator.cmod.core.ProtonPackageManager;
import com.winlator.cmod.ui.settings.DriverOption;
import com.winlator.cmod.ui.settings.RuntimeSettingsSupportKt;
import com.winlator.cmod.ui.settings.SettingsCatalog;
import com.winlator.cmod.ui.settings.WineRuntimeOption;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;
import okhttp3.OkHttpClient;
import okhttp3.Request;

/** Opening the settings of a game asks nobody on the network; what "Tải thêm" brought is shown without asking again. */
public class AgvnMoreListTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();
    private final List<URI> asked = Collections.synchronizedList(new ArrayList<>());
    private ProxySelector before;
    private Context phone;

    /** Every connection of HttpURLConnection and OkHttp is written down, and goes nowhere. */
    @Before
    public void setUp() throws IOException {
        ProtonPackageManager.getPackages(); // its client lives on, for other tests too: made now, it is not in the trap
        before = ProxySelector.getDefault();
        ProxySelector.setDefault(new ProxySelector() {
            @Override
            public List<Proxy> select(URI uri) {
                asked.add(uri);
                return Collections.singletonList(new Proxy(Proxy.Type.HTTP, new InetSocketAddress("127.0.0.1", 1)));
            }

            @Override
            public void connectFailed(URI uri, SocketAddress address, IOException e) {}
        });
        File files = tmp.newFolder("files");
        SharedPreferences nothingSaved = (SharedPreferences) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SharedPreferences.class}, (self, get, args) -> args.length == 2 ? args[1] : null);
        Resources texts = new Resources(null, null, null) {
            @Override
            public String[] getStringArray(int id) {
                return id == R.array.dxvk_version_entries ? new String[]{"2.3.1", "1.10.3"} : new String[0];
            }
        };
        phone = new ContextWrapper(null) {
            @Override
            public File getFilesDir() {
                return files;
            }

            @Override
            public Resources getResources() {
                return texts;
            }

            @Override
            public SharedPreferences getSharedPreferences(String name, int mode) {
                return nothingSaved;
            }
        };
    }

    @After
    public void tearDown() throws Exception {
        ProxySelector.setDefault(before);
        AgvnMoreList.VERSIONS.forget();
        AgvnMoreList.DRIVERS.forget();
    }

    private SettingsCatalog catalog(String dxvk) throws Exception {
        return BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE, (scope, done) ->
                RuntimeSettingsSupportKt.loadSettingsCatalog(phone, true, dxvk, "None", "", "", "System", done));
    }

    @Test
    public void openingTheSettingsAsksNobody() throws Exception {
        SettingsCatalog catalog = catalog("2.3.1");
        assertEquals(Arrays.asList("2.3.1", "1.10.3"), catalog.getDxvk().getAll());
        catalog("1.10.3"); // the player picks another version
        List<WineRuntimeOption> wine = BuildersKt.runBlocking(EmptyCoroutineContext.INSTANCE, (scope, done) ->
                RuntimeSettingsSupportKt.loadWineRuntimeOptions(phone, done));
        assertFalse("Proton's packages are known without asking", wine.isEmpty());
        assertEquals("asked on the network", Collections.emptyList(), asked);
        try {
            new OkHttpClient().newCall(new Request.Builder().url("https://example.org/").build()).execute();
            fail("the trap lets it through");
        } catch (IOException e) {
            assertEquals("the trap sees what is asked", "example.org", asked.get(0).getHost());
        }
    }

    @Test
    public void whatCameIsShownWithoutAskingAgain() throws Exception {
        AgvnGithubFile file = AgvnGithubFile.ofRelease(5, null);
        came(AgvnMoreList.DRIVERS, Collections.singletonList(driver("Repo", file)));

        DriverOption driver = null;
        for (DriverOption d : catalog("2.3.1").getDrivers()) if (d.getId().equals("Turnip 26.3")) driver = d;
        assertTrue("listed", driver != null);
        assertFalse(driver.getInstalled());
        assertEquals("https://example.org/t.zip", driver.getRemoteUrl());
        assertEquals("what GitHub says of it goes with it", file, driver.getRemoteFile());
        assertEquals(Collections.emptyList(), asked);

        came(AgvnMoreList.VERSIONS, "[]");
        AgvnMoreList.VERSIONS.forget();
        assertNull("another address was set", AgvnMoreList.VERSIONS.getFound());
        assertFalse(AgvnMoreList.VERSIONS.getWhole());
    }

    @Test
    public void whatARepositoryToldStaysWhenItDoesNotAnswer() throws Exception {
        RemoteDriverCatalog.Entry kept = driver(RepositoryManagerDialog.loadDriverRepos(phone, 0).get(1).name, null);
        came(AgvnMoreList.DRIVERS, Arrays.asList(kept, driver("Not asked any more", null)));
        AgvnMoreList.DRIVERS.fetch(phone); // into the trap
        assertEquals(Collections.singletonList(kept), AgvnMoreList.DRIVERS.getFound());
        assertFalse("can be asked again", AgvnMoreList.DRIVERS.getWhole());
    }

    private static RemoteDriverCatalog.Entry driver(String repository, AgvnGithubFile file) throws Exception {
        Constructor<RemoteDriverCatalog.Entry> entry = RemoteDriverCatalog.Entry.class.getDeclaredConstructor(
                String.class, String.class, String.class, AgvnGithubFile.class);
        entry.setAccessible(true);
        return entry.newInstance(repository, "Turnip 26.3", "https://example.org/t.zip", file);
    }

    /** As if everybody had answered. */
    static void came(AgvnMoreList<?> list, Object answer) throws Exception {
        Method set = AgvnMoreList.class.getDeclaredMethod("setFound", Object.class);
        set.setAccessible(true);
        set.invoke(list, answer);
        set = AgvnMoreList.class.getDeclaredMethod("setWhole", boolean.class);
        set.setAccessible(true);
        set.invoke(list, true);
    }
}
