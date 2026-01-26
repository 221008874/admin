module org.boda.admin {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires com.dlsc.formsfx;
    requires org.kordamp.ikonli.javafx;
    requires eu.hansolo.tilesfx;
    requires com.fasterxml.jackson.core;
    requires com.fasterxml.jackson.databind;
    requires java.net.http;
    requires java.sql;
    requires org.json;
    requires org.apache.pdfbox;
    requires java.desktop;
    requires javafx.swing;

    opens org.boda.admin to javafx.fxml;
    exports org.boda.admin;


    opens org.boda.admin.LoginAndReg to javafx.fxml;
    opens org.boda.admin.MainBage to javafx.fxml;
    opens org.boda.admin.MainBage.MainBageOperations to javafx.fxml;
}