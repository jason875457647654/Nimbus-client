package com.nimbusclient.launcher.settings;

import com.nimbusclient.launcher.model.Account;
import com.nimbusclient.launcher.model.LauncherProfile;

import java.util.ArrayList;
import java.util.List;

/** The launcher's single top-level settings file: {@code <launcherDir>/launcher-settings.json}. */
public class LauncherSettings {

    public List<LauncherProfile> profiles = new ArrayList<>();
    public String selectedProfileId = "";

    public List<Account> accounts = new ArrayList<>();
    public String selectedAccountUuid = "";

    public String language = "en_us";
    public boolean darkMode = true;
    public String gameDirectory = ""; // blank = <launcherDir>/instances/<profileId>

    /**
     * Your Azure AD application (client) ID - see BUILD.md "Microsoft sign-in setup".
     * Microsoft requires every application that uses their sign-in to have its own
     * registered client ID; there is no single ID this project could ship that would
     * work for everyone, so this starts blank and the Account page will say so until
     * it's filled in.
     */
    public String microsoftClientId = "";
}
