package org.githubio.desktop_beleza.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.model.dao.ModeloDAO;

import java.net.URL;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ResourceBundle;

public class ModeloController implements Initializable {

    private static final int IDADE_MINIMA_MODELO = 14;
    private static final int IDADE_MAXIMA_MODELO = 120;
    private static final DateTimeFormatter FORMATO_DATA_NASCIMENTO =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    @FXML private TableView<Modelo> tabelaModelos;
    @FXML private TableColumn<Modelo, String> colNome;
    @FXML private TableColumn<Modelo, String> colTelefone;
    @FXML private TableColumn<Modelo, String> colEmail;
    @FXML private TableColumn<Modelo, String> colDataNascimento;
    @FXML private TableColumn<Modelo, Void> colAcoes;
    @FXML private TextField txtBuscar;

    private final ModeloDAO dao = new ModeloDAO();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colNome.setCellValueFactory(new PropertyValueFactory<>("nome"));
        colTelefone.setCellValueFactory(new PropertyValueFactory<>("telefone"));

        colTelefone.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String tel, boolean empty) {
                super.updateItem(tel, empty);
                setText(empty || tel == null ? null : formatarTelefone(somenteNumeros(tel)));
            }
        });

        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colDataNascimento.setCellValueFactory(new PropertyValueFactory<>("dataNascimentoFormatada"));

        colAcoes.setCellValueFactory(param -> new ReadOnlyObjectWrapper<>(null));
        configurarColunaAcoes();

        atualizarTabela();
    }

    private void atualizarTabela() {
        tabelaModelos.setItems(
                FXCollections.observableArrayList(dao.lerTodos())
        );
    }

    private void configurarColunaAcoes() {
        colAcoes.setCellFactory(param -> new TableCell<>() {
            private final Button btnEdit = new Button("");
            private final Button btnDel = new Button("");
            private final HBox container = new HBox(10, btnEdit, btnDel);

            {
                btnEdit.getStyleClass().add("editar");
                btnDel.getStyleClass().add("excluir");
                container.setAlignment(Pos.CENTER);

                btnEdit.setOnAction(e -> abrirDialogoEdicao(getTableRow().getItem()));
                btnDel.setOnAction(e -> confirmarExclusao(getTableRow().getItem()));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow().getItem() == null) {
                    setGraphic(null);
                } else {
                    setGraphic(container);
                }
            }
        });
    }

    private void abrirDialogoEdicao(Modelo modelo) {
        if (modelo == null) return;

        boolean isNovo = (modelo.getId() == 0);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(isNovo ? "Novo Modelo" : "Editar Modelo");
        dialog.getDialogPane().getStyleClass().add("model-dialog");
        var stylesheet = ModeloController.class.getResource("/org/githubio/desktop_beleza/css/style.css");
        if (stylesheet != null) {
            dialog.getDialogPane().getStylesheets().add(stylesheet.toExternalForm());
        }

        ButtonType btnSalvarType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSalvarType, ButtonType.CANCEL);

        TextField txtNome = new TextField(modelo.getNome());
        TextField txtTel = new TextField(); // preenchido mais abaixo, já com a máscara
        TextField txtEmail = new TextField(modelo.getEmail());
        DatePicker dpNascimento = new DatePicker();
        txtNome.getStyleClass().add("model-dialog-field");
        txtTel.getStyleClass().add("model-dialog-field");
        txtEmail.getStyleClass().add("model-dialog-field");
        dpNascimento.getStyleClass().add("model-dialog-field");
        dpNascimento.setMaxWidth(Double.MAX_VALUE);
        dpNascimento.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(LocalDate data) {
                return data == null ? "" : FORMATO_DATA_NASCIMENTO.format(data);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) {
                    return null;
                }
                return LocalDate.parse(texto.trim(), FORMATO_DATA_NASCIMENTO);
            }
        });
        dpNascimento.getEditor().setTextFormatter(new TextFormatter<>(change -> {
            if (!change.isContentChange()) {
                return change;
            }

            String textoNovo = change.getControlNewText();
            int posicaoCursor = Math.min(change.getCaretPosition(), textoNovo.length());
            int digitosAntesDoCursor = contarDigitos(textoNovo, posicaoCursor);

            String textoOriginal = change.getControlText();
            int inicioRemocao = change.getRangeStart();
            int fimRemocao = change.getRangeEnd();
            boolean apagouSomenteBarra = change.getText().isEmpty()
                    && fimRemocao == inicioRemocao + 1
                    && textoOriginal.charAt(inicioRemocao) == '/'
                    && contarDigitos(textoOriginal, fimRemocao)
                    == contarDigitos(textoOriginal, inicioRemocao);

            if (apagouSomenteBarra) {
                boolean backspace = change.getControlCaretPosition() > inicioRemocao;
                int indiceDigito = backspace
                        ? contarDigitos(textoOriginal, inicioRemocao) - 1
                        : contarDigitos(textoOriginal, fimRemocao);
                StringBuilder digitosOriginais = new StringBuilder(textoOriginal.replaceAll("\\D", ""));
                if (indiceDigito >= 0 && indiceDigito < digitosOriginais.length()) {
                    digitosOriginais.deleteCharAt(indiceDigito);
                    textoNovo = digitosOriginais.toString();
                    digitosAntesDoCursor = Math.max(0,
                            contarDigitos(textoOriginal, change.getControlCaretPosition())
                                    - (backspace ? 1 : 0));
                }
            }

            String digitos = textoNovo.replaceAll("\\D", "");
            if (digitos.length() > 8) {
                digitos = digitos.substring(0, 8);
            }

            StringBuilder formatada = new StringBuilder(digitos);
            if (digitos.length() >= 2) {
                formatada.insert(2, '/');
            }
            if (digitos.length() >= 4) {
                formatada.insert(5, '/');
            }

            int cursorFormatado = digitosAntesDoCursor;
            if (digitosAntesDoCursor >= 2 && digitos.length() >= 2) {
                cursorFormatado++;
            }
            if (digitosAntesDoCursor >= 4 && digitos.length() >= 4) {
                cursorFormatado++;
            }

            change.setRange(0, change.getControlText().length());
            change.setText(formatada.toString());
            change.setCaretPosition(Math.min(cursorFormatado, formatada.length()));
            change.setAnchor(Math.min(cursorFormatado, formatada.length()));
            return change;
        }));

        dpNascimento.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate data, boolean vazio) {
                super.updateItem(data, vazio);

                if (vazio || data == null) {
                    setDisable(false);
                    setStyle("");
                    return;
                }

                if (data.isAfter(LocalDate.now())) {
                    // dia futuro: fica desabilitado e não dá para clicar
                    setDisable(true);
                    setStyle("-fx-opacity: 0.4;");
                } else {
                    setDisable(false);
                    setStyle(LocalDate.now().equals(data) ? "-fx-text-fill: #000000;" : "");
                }
            }
        });

        // CORRIGIDO: preenche o DatePicker com a data já salva (edição)
        if (modelo.getData_nascimento() != null) {
            dpNascimento.setValue(modelo.getData_nascimento());
        }

        TextFormatter<String> nomeFormatter = new TextFormatter<>(change -> {
            if (change.getControlNewText().matches("[a-zA-ZÀ-ú ]*")) {
                return change;
            }
            return null;
        });
        txtNome.setTextFormatter(nomeFormatter);

        // Máscara de telefone: (12) 9 1234-5678
        TextFormatter<String> telefoneFormatter = new TextFormatter<>(change -> {
            if (!change.isContentChange()) {
                return change;
            }

            String digitos = change.getControlNewText().replaceAll("\\D", "");
            if (digitos.length() > 11) {
                digitos = digitos.substring(0, 11);
            }

            String formatado = formatarTelefone(digitos);

            change.setRange(0, change.getControlText().length());
            change.setText(formatado);
            change.setCaretPosition(formatado.length());
            change.setAnchor(formatado.length());
            return change;
        });
        txtTel.setTextFormatter(telefoneFormatter);
        txtTel.setPromptText("(00) 0 0000-0000");

        // Mostra o telefone já salvo com a máscara (edição)
        txtTel.setText(formatarTelefone(somenteNumeros(modelo.getTelefone())));

        VBox formulario = new VBox(12,
                criarCampoFormulario("Nome", txtNome),
                criarCampoFormulario("Telefone", txtTel),
                criarCampoFormulario("Email", txtEmail),
                criarCampoFormulario("Data de nascimento", dpNascimento)
        );
        formulario.getStyleClass().add("model-dialog-form");
        dialog.getDialogPane().setContent(formulario);
        dialog.getDialogPane().setPrefWidth(430);

        final Button btnSalvar = (Button) dialog.getDialogPane().lookupButton(btnSalvarType);
        btnSalvar.getStyleClass().add("panel-button-primary");
        Button btnCancelar = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        btnCancelar.getStyleClass().add("panel-button-secondary");

        btnSalvar.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            // Só os números, sem parênteses, espaços e hífen
            String telRaw = somenteNumeros(txtTel.getText());
            String email = txtEmail.getText();
            String dataDigitada = dpNascimento.getEditor().getText().trim();

            if (txtNome.getText().isBlank()
                    || telRaw.isBlank()
                    || email.isBlank()
                    || dataDigitada.isBlank()) {
                mostrarAlerta("Campos obrigatórios", "Preencha todos os campos antes de salvar.");
                event.consume();
                return;
            }

            LocalDate dataEscolhida;
            try {
                dataEscolhida = LocalDate.parse(dataDigitada, FORMATO_DATA_NASCIMENTO);
            } catch (DateTimeParseException ex) {
                mostrarAlerta(Alert.AlertType.ERROR, "Data inválida",
                        "Informe uma data de nascimento válida no formato dd/MM/aaaa.");
                event.consume();
                return;
            }

            if (telRaw.length() < 11) {
                mostrarAlerta("Erro no Telefone", "O telefone deve conter 11 dígitos.");
                event.consume();
                return;
            }

            if (!email.contains("@") || !email.contains(".")) {
                mostrarAlerta("Erro no Email", "Por favor, insira um e-mail válido.");
                event.consume();
                return;
            }

            LocalDate hoje = LocalDate.now();
            if (dataEscolhida.isAfter(hoje.minusYears(IDADE_MINIMA_MODELO))) {
                mostrarAlerta(Alert.AlertType.ERROR, "Idade mínima não atendida",
                        "O modelo deve ter pelo menos " + IDADE_MINIMA_MODELO + " anos completos.");
                event.consume();
                return;
            }

            if (dataEscolhida.isBefore(hoje.minusYears(IDADE_MAXIMA_MODELO))) {
                mostrarAlerta(Alert.AlertType.ERROR, "Idade inválida",
                        "A idade máxima permitida para o modelo é de " + IDADE_MAXIMA_MODELO + " anos.");
                event.consume();
                return;
            }

            modelo.setNome(txtNome.getText());
            modelo.setTelefone(telRaw);
            modelo.setEmail(email);
            modelo.setData_nascimento(dataEscolhida);

            try {
                if (isNovo) {
                    dao.cadastrar(modelo);
                } else {
                    dao.atualizar(modelo);
                }
                atualizarTabela();
                if (isNovo) {
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Cadastro concluído",
                            "Modelo cadastrado com sucesso.");
                }
            } catch (RuntimeException ex) {
                event.consume();
                Throwable causa = ex;
                while (causa.getCause() != null) {
                    causa = causa.getCause();
                }
                String detalhe = causa.getMessage();
                mostrarAlerta("Erro ao salvar modelo",
                        detalhe == null || detalhe.isBlank()
                                ? "Não foi possível salvar o modelo. Confira os dados e a conexão com o banco."
                                : detalhe);
            }
        });

        dialog.showAndWait();
    }

    private VBox criarCampoFormulario(String titulo, Control campo) {
        Label label = new Label(titulo);
        label.getStyleClass().add("model-dialog-label");
        return new VBox(5, label, campo);
    }

    // Recebe só dígitos (ex.: 12912345678) e devolve (12) 9 1234-5678
    private String formatarTelefone(String d) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            if (i == 0) sb.append('(');
            if (i == 2) sb.append(") ");
            if (i == 3) sb.append(' ');
            if (i == 7) sb.append('-');
            sb.append(d.charAt(i));
        }
        return sb.toString();
    }

    private String somenteNumeros(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }

    private int contarDigitos(String texto, int fim) {
        return (int) texto.substring(0, Math.min(fim, texto.length()))
                .chars()
                .filter(Character::isDigit)
                .count();
    }

    private void mostrarAlerta(String titulo, String mensagem) {
        mostrarAlerta(Alert.AlertType.WARNING, titulo, mensagem);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensagem) {
        Alert alert = new Alert(tipo);
        javafx.stage.Window owner = javafx.stage.Window.getWindows().stream()
                .filter(javafx.stage.Window::isFocused)
                .findFirst()
                .orElse(null);
        if (owner != null) {
            alert.initOwner(owner);
            alert.initModality(javafx.stage.Modality.WINDOW_MODAL);
        }
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensagem);
        alert.showAndWait();
    }

    private void confirmarExclusao(Modelo modelo) {
        if (modelo == null) return;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Excluir " + modelo.getNome() + "?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(r -> {
            if (r == ButtonType.YES) {
                if (dao.excluir(modelo.getId())) {
                    atualizarTabela();
                } else {
                    Alert aviso = new Alert(Alert.AlertType.WARNING);
                    aviso.setTitle("Não foi possível excluir");
                    aviso.setHeaderText(null);
                    aviso.setContentText("Este modelo tem um agendamento e não será possível excluí-lo.");
                    aviso.showAndWait();
                }
            }
        });
    }

    @FXML
    private void abrirTelaAdcionarPopUp() {
        abrirDialogoEdicao(new Modelo());
    }

    @FXML
    private void buscar() {
        String t = txtBuscar.getText().toLowerCase();
        if (t.isEmpty()) {
            atualizarTabela();
        } else {
            tabelaModelos.setItems(FXCollections.observableArrayList(
                    dao.lerTodos().stream()
                            .filter(m -> m.getNome().toLowerCase().contains(t) ||
                                    m.getEmail().toLowerCase().contains(t))
                            .toList()
            ));
        }
    }
}