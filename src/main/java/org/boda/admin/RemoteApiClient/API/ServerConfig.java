// File: org/boda/drmostafa/Database/RemoteApiClient/ServerConfig.java
package org.boda.admin.RemoteApiClient.API;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.*;
import java.util.Properties;

public class ServerConfig {
    private static final Properties props = new Properties();
    private static final String DEFAULT_HOST = "192.168.1.1";
    private static final String DEFAULT_PORT = "8080";
    private static final String CONFIG_FILENAME = "config.properties";
    private static final String APP_DIR = ".AdminConfig";

    private static File userConfigFile;

    static {
        // Initialize config file path: ~/.clinicapp/config.properties
        String userHome = System.getProperty("user.home");
        userConfigFile = new File(userHome, APP_DIR + File.separator + CONFIG_FILENAME);

        // 1. Try to load from user's writable directory
        if (userConfigFile.exists()) {
            try (FileReader reader = new FileReader(userConfigFile)) {
                props.load(reader);
                System.out.println("✅ Loaded user config from: " + userConfigFile.getAbsolutePath());
            } catch (IOException e) {
                System.err.println("❌ Failed to read user config: " + e.getMessage());
            }
        }
        // 2. Fallback: Try bundled config (in src/main/resources)
        else {
            try (InputStream is = ServerConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILENAME)) {
                if (is != null) {
                    props.load(is);
                    System.out.println("📎 Loaded default config from classpath");
                } else {
                    System.err.println("⚠️ config.properties not found, using defaults");
                }
            } catch (IOException e) {
                System.err.println("❌ Failed to load bundled config: " + e.getMessage());
            }
        }

        // Ensure defaults are set
        if (!props.containsKey("server.host")) {
            props.setProperty("server.host", DEFAULT_HOST);
        }
        if (!props.containsKey("server.port")) {
            props.setProperty("server.port", DEFAULT_PORT);
        }
    }

    public static String getServerHost() {
        return props.getProperty("server.host", DEFAULT_HOST);
    }

    public static String getServerPort() {
        return props.getProperty("server.port", DEFAULT_PORT);
    }

    public static String getServerBaseUrl(String endpoint) {
        return "http://" + getServerHost() + ":" + getServerPort() + "/api/" + endpoint;
    }

    /**
     * Save new server config (called from UI)
     */
    public static void saveConfig(String host, String port) {
        props.setProperty("server.host", host);
        props.setProperty("server.port", port);

        // Create dir if not exists
        userConfigFile.getParentFile().mkdirs();

        try (FileWriter writer = new FileWriter(userConfigFile)) {
            props.store(writer, "Clinic App - Server Configuration");
            System.out.println("💾 Server config saved to: " + userConfigFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("❌ Failed to save config: " + e.getMessage());
            throw new RuntimeException("Could not save server configuration", e);
        }
    }

    /**
     * Check if this is the first time (no user config exists)
     */
    public static boolean isFirstTime() {
        return !userConfigFile.exists();
    }

    /**
     * Test if server is reachable
     */
    public static boolean isServerReachable() {
        try {
            URL url = new URL(getServerBaseUrl("health")); // Assumes /api/health exists
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setConnectTimeout(3000); // 3 seconds
            con.setReadTimeout(3000);
            int responseCode = con.getResponseCode();
            return responseCode == 200 || responseCode == 401 || responseCode == 403; // UP or secured
        } catch (Exception e) {
            return false;
        }
    }

    public static String diagnoseConnection() {
        String host = getServerHost();
        String port = getServerPort();
        String urlStr = "http://" + host + ":" + port + "/api/health";

        try {
            URL url = new URL(urlStr);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setConnectTimeout(3000);
            con.setReadTimeout(3000);
            int code = con.getResponseCode();
            return "connected";
        } catch (java.net.ConnectException |
                 java.net.NoRouteToHostException |
                 java.net.UnknownHostException e) {
            return "ip-error";
        } catch (java.net.SocketTimeoutException e) {
            return "server-down";
        } catch (Exception e) {
            return "server-down";
        }
    }
}