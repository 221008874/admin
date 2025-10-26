package org.boda.admin.RemoteApiClient.API;

import java.io.IOException;

public interface RemoteTellerAPI {
    boolean addTeller(String name, String email, String password, String serviceType, String role) throws IOException;
    String[] getActiveTellers() throws IOException;

    boolean deleteTeller(String email) throws IOException; // Renamed from deactivateTeller
}