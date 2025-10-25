package org.boda.admin.RemoteApiClient.API;

import org.boda.admin.Data.Model.AdminDataModel;
import org.boda.admin.RemoteApiClient.API.RemoteAdminAPI;
import java.io.IOException;

public interface RemoteAdminAPI {
    boolean isAdminExists() throws IOException;
    AdminDataModel registerFirstAdmin(AdminDataModel admin) throws IOException;
    AdminDataModel login(String email, String password) throws IOException;
}