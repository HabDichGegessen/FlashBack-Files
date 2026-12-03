package de.dhbw.photoalbum.ui;

import de.dhbw.photoalbum.application.usecase.Result;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.BiFunction;

/**
 * Dialog „Foto beschreiben“ (FA-05), Beschriftungen wie im Prototyp. Wie {@link AlbumNameDialog}: Beim Speichern
 * ruft er den Use Case auf; bei {@code error} zeigt er die Meldung aus dem {@link Result} und bleibt offen, sonst
 * schließt er und liefert das {@code Result}. Abbrechen ruft nichts auf (UC-07 3a).
 */
final class PhotoDescriptionDialog extends Dialog<Result<?>> {

    private Result<?> confirmedResult;

    PhotoDescriptionDialog(String currentTitle, String currentDescription,
                           BiFunction<String, String, Result<?>> useCase) {
        setTitle("Foto beschreiben");
        setHeaderText("Foto beschreiben");

        TextField title = new TextField(currentTitle);
        title.setPromptText("z. B. Letzter Abend am Strand");
        TextArea description = new TextArea(currentDescription);
        description.setPromptText("Was ist auf dem Foto passiert?");
        description.setWrapText(true);
        description.setPrefRowCount(4);
        Label error = new Label();
        error.setWrapText(true);
        error.getStyleClass().add("dialog-error");
        title.textProperty().addListener((observable, oldText, newText) -> error.setText(""));
        description.textProperty().addListener((observable, oldText, newText) -> error.setText(""));
        getDialogPane().setContent(new VBox(6, new Label("Titel (optional)"), title,
                new Label("Beschreibung (optional)"), description, error));
        getDialogPane().setPrefWidth(460);
        FlashbackStyle.style(this);

        ButtonType save = new ButtonType("Speichern", ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(new ButtonType("Abbrechen", ButtonData.CANCEL_CLOSE), save);
        getDialogPane().lookupButton(save).getStyleClass().add("primary-button");
        getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            Result<?> result = useCase.apply(title.getText(), description.getText());
            if (result instanceof Result.Error<?> failure) {
                error.setText(failure.reason().message());
                event.consume();
            } else {
                confirmedResult = result;
            }
        });
        setResultConverter(button -> button == save ? confirmedResult : null);
        Platform.runLater(title::requestFocus);
    }
}
