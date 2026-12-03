package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.usecase.Result;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/**
 * Dialog zum Anlegen (FA-06) und Umbenennen (FA-08) eines Albums, Beschriftungen wie im Prototyp. Beim Bestätigen
 * ruft er den übergebenen Use Case auf. Bei {@code error} zeigt er die Meldung aus dem {@link Result} und bleibt
 * offen; bei {@code ok} und {@code warning} schließt er und liefert das {@code Result}. Abbrechen ruft nichts auf.
 */
final class AlbumNameDialog extends Dialog<Result<?>> {

    private Result<?> confirmedResult;

    AlbumNameDialog(String title, String confirmText, String currentName, Function<String, Result<?>> useCase) {
        setTitle(title);
        setHeaderText(title);

        Label label = new Label("Albumname");
        label.getStyleClass().add("form-label");
        TextField name = new TextField(currentName);
        name.setPromptText("z. B. Abifahrt 2026");
        Label error = new Label();
        error.setWrapText(true);
        error.getStyleClass().add("dialog-error");
        name.textProperty().addListener((observable, oldText, newText) -> error.setText(""));
        getDialogPane().setContent(new VBox(6, label, name, error));
        getDialogPane().setPrefWidth(460);
        FlashbackStyle.style(this);

        ButtonType confirm = new ButtonType(confirmText, ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(new ButtonType("Abbrechen", ButtonData.CANCEL_CLOSE), confirm);
        getDialogPane().lookupButton(confirm).getStyleClass().add("primary-button");
        getDialogPane().lookupButton(confirm).addEventFilter(ActionEvent.ACTION, event -> {
            Result<?> result = useCase.apply(name.getText());
            if (result instanceof Result.Error<?> failure) {
                error.setText(failure.reason().message());
                event.consume();
            } else {
                confirmedResult = result;
            }
        });
        setResultConverter(button -> button == confirm ? confirmedResult : null);
        Platform.runLater(name::requestFocus);
    }
}
