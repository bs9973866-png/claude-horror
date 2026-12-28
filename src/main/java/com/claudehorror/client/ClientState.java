package com.claudehorror.client;

import com.claudehorror.HorrorMod;

/** Client side values sent by the server. Has no client-only imports. */
public class ClientState {
    public static int fear;
    public static int scareTicks;

    public static void setFear(int value) {
        fear = value;
    }

    public static void scare(int ticks) {
        if (HorrorMod.JUMPSCARES.get()) scareTicks = ticks;
    }
}
