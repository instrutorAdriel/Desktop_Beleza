package org.githubio.desktop_beleza.util;

import javafx.scene.control.TextFormatter;
import javafx.scene.control.TextInputControl;

import java.util.function.UnaryOperator;

public class CampoUtil {

    private CampoUtil() {}

    /**
     * Impede espaços em branco (espaço, tab, etc.) nos campos informados,
     * seja digitando ou colando texto.
     */
    public static void bloquearEspacos(TextInputControl... campos) {
        for (TextInputControl campo : campos) {
            if (campo == null) continue;

            UnaryOperator<TextFormatter.Change> filtro = change -> {
                if (change.isContentChange()) {
                    String original = change.getText();
                    String limpo = original.replaceAll("\\s+", "");
                    if (!limpo.equals(original)) {
                        change.setText(limpo);
                        int pos = change.getRangeStart() + limpo.length();
                        change.setCaretPosition(pos);
                        change.setAnchor(pos);
                    }
                }
                return change;
            };
            campo.setTextFormatter(new TextFormatter<>(filtro));
        }
    }
}