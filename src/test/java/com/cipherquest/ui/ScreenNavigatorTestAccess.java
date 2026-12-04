package com.cipherquest.ui;

import com.cipherquest.core.GameSession;

public final class ScreenNavigatorTestAccess {
    private ScreenNavigatorTestAccess() {}

    public static void setSession(GameSession session) {
        ScreenNavigator.setSession(session);
    }
}
