package com.oxevy.bundle.client.gui.pausescreen;

public interface ClientTranslationsAccess {
    // what a key translates to without server or world resource packs, or null if only those packs translate it
    String oxevybundle$clientTranslation(String key);
}
