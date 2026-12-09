package com.davide.inkcompanion;

/** Personal PC provisioning is excluded from the public build. */
final class Setup {
    static String fetch() throws Exception {
        throw new java.io.IOException("Enter your own OpenAI API key in Settings.");
    }
}
