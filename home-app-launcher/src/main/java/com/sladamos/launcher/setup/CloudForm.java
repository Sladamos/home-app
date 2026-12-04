package com.sladamos.launcher.setup;

import java.awt.event.ActionListener;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class CloudForm {

    private final SetupLook setupLook;
    private final ResourceBundle texts;
    private final ConnectionStringReader connectionStringReader = new ConnectionStringReader();
    private final JTextField connectionString;
    private final JPasswordField databasePassword;
    private final JTextField endpoint;
    private final JTextField region;
    private final JTextField bucket;
    private final JTextField accessKeyId;
    private final JPasswordField secretAccessKey;

    public CloudForm(SetupLook setupLook, ResourceBundle texts) {
        this.setupLook = setupLook;
        this.texts = texts;
        this.connectionString = setupLook.textField();
        this.databasePassword = setupLook.passwordField();
        this.endpoint = setupLook.textField();
        this.region = setupLook.textField();
        this.bucket = setupLook.textField();
        this.accessKeyId = setupLook.textField();
        this.secretAccessKey = setupLook.passwordField();
    }

    public JComponent panel() {
        JPanel column = setupLook.transparent(null);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.add(setupLook.sectionTitle(texts.getString("setup.form.database")));
        column.add(setupLook.labelled(texts.getString("setup.form.connectionString"), connectionString));
        column.add(setupLook.labelled(texts.getString("setup.form.databasePassword"), databasePassword));
        column.add(setupLook.sectionTitle(texts.getString("setup.form.covers")));
        column.add(setupLook.labelled(texts.getString("setup.form.endpoint"), endpoint));
        column.add(setupLook.labelled(texts.getString("setup.form.region"), region));
        column.add(setupLook.labelled(texts.getString("setup.form.bucket"), bucket));
        column.add(setupLook.labelled(texts.getString("setup.form.accessKeyId"), accessKeyId));
        column.add(setupLook.labelled(texts.getString("setup.form.secretAccessKey"), secretAccessKey));
        return column;
    }

    public void onEnter(ActionListener actionListener) {
        fields().forEach(field -> field.addActionListener(actionListener));
    }

    public boolean hasInput() {
        return fields().stream().anyMatch(field -> field.getDocument().getLength() > 0);
    }

    public Optional<CloudSettings> cloudSettings() {
        String password = new String(databasePassword.getPassword());
        Optional<DatabaseSettings> database = connectionStringReader.read(connectionString.getText(), password);
        CoverStorageSettings coverStorage = new CoverStorageSettings(
                endpoint.getText().strip(),
                region.getText().strip(),
                bucket.getText().strip(),
                accessKeyId.getText().strip(),
                new String(secretAccessKey.getPassword()).strip());
        return database.map(settings -> new CloudSettings(settings, coverStorage, true));
    }

    private List<JTextField> fields() {
        return List.of(connectionString, databasePassword, endpoint, region, bucket, accessKeyId, secretAccessKey);
    }
}
