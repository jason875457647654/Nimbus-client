package com.nimbusclient.launcher;

import com.nimbusclient.launcher.auth.MicrosoftAuthService;
import com.nimbusclient.launcher.install.FabricInstaller;
import com.nimbusclient.launcher.install.MinecraftInstaller;
import com.nimbusclient.launcher.launch.GameLauncher;
import com.nimbusclient.launcher.modpack.ModpackManager;
import com.nimbusclient.launcher.settings.SettingsManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Holds the one instance of each backend service so pages don't have to re-construct them. */
public final class AppContext {

    public static final AppContext INSTANCE = new AppContext();

    public final SettingsManager settings = SettingsManager.get();
    public final MicrosoftAuthService authService = new MicrosoftAuthService();
    public final MinecraftInstaller minecraftInstaller = new MinecraftInstaller();
    public final FabricInstaller fabricInstaller = new FabricInstaller();
    public final GameLauncher gameLauncher = new GameLauncher();
    public final ModpackManager modpackManager = new ModpackManager();

    /** One shared, bounded-growth background thread pool for installs/downloads/launches, so UI work never blocks on them. */
    public final ExecutorService ioExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "nimbus-io");
        t.setDaemon(true);
        return t;
    });

    /** Live, in-memory only - the Minecraft access token for the current session (never written to disk). */
    public volatile String currentMinecraftAccessToken;

    private AppContext() {
    }
}
