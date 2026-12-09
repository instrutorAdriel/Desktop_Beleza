module org.githubio.desktop_beleza {
    requires javafx.controls;
    requires javafx.fxml;


    requires org.kordamp.bootstrapfx.core;
    requires java.sql;
    requires spring.security.crypto;
    requires java.desktop;
    requires java.dotenv;
    requires atlantafx.base;
    requires mysql.connector.j;
    requires jakarta.mail;
    requires jdk.compiler;
    requires cloudinary.core;

    opens org.githubio.desktop_beleza to javafx.fxml;
    exports org.githubio.desktop_beleza;
    exports org.githubio.desktop_beleza.config;
    opens org.githubio.desktop_beleza.config to javafx.fxml;
    exports org.githubio.desktop_beleza.model;
    opens org.githubio.desktop_beleza.model to javafx.fxml;
    exports org.githubio.desktop_beleza.service;
    opens org.githubio.desktop_beleza.service to javafx.fxml;
    opens org.githubio.desktop_beleza.controller.forms to javafx.fxml;
    exports org.githubio.desktop_beleza.controller.forms;
    opens org.githubio.desktop_beleza.controller.view to javafx.fxml;
    exports org.githubio.desktop_beleza.controller.view;
    opens org.githubio.desktop_beleza.model.dto to javafx.fxml;
    exports org.githubio.desktop_beleza.model.dto;
}
