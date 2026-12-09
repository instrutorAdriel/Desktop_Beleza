
package org.githubio.desktop_beleza.controller.forms;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.service.ModeloService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.format.DateTimeParseException;

public class ModeloFormController {

    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private TextField txtNome;
    @FXML private TextField txtTelefone;
    @FXML private TextField txtEmail;
    @FXML private DatePicker dpNascimento;
    @FXML private Button btnSalvar;
    @FXML private Button btnCancelar;

    private final ModeloService modeloService = new ModeloService();
    private Modelo modeloEdicao;

    private static final DateTimeFormatter FORMATADOR_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu")
                    .withResolverStyle(ResolverStyle.STRICT);

    @FXML
    public void initialize() {
        configurarMascaras();
        configurarDatePicker();
    }

    public void setModeloEdicao(Modelo modelo) {
        this.modeloEdicao = modelo;

        lblTitulo.setText("Editar Modelo");
        lblSubtitulo.setText("Altere os dados cadastrais do modelo selecionado.");
        btnSalvar.setText("Salvar Alterações");

        txtNome.setText(modelo.getNome());
        txtTelefone.setText(formatarTelefone(somenteNumeros(modelo.getTelefone())));
        txtEmail.setText(modelo.getEmail());
        dpNascimento.setValue(modelo.getData_nascimento());
    }

    @FXML
    private void onSalvarClick() {
        try {

            String textoData = dpNascimento.getEditor().getText();

            LocalDate dataNascimento;

            try {
                if (textoData == null || textoData.isBlank()) {
                    AlertaUtil.exibirAlerta(
                            Alert.AlertType.WARNING,
                            "Data Inválida",
                            "Informe a data de nascimento."
                    );
                    return;
                }

                dataNascimento = LocalDate.parse(textoData, FORMATADOR_DATA);

                if (dataNascimento.isAfter(LocalDate.now())) {
                    AlertaUtil.exibirAlerta(
                            Alert.AlertType.WARNING,
                            "Data Inválida",
                            "A data de nascimento não pode ser futura."
                    );
                    return;
                }

            } catch (DateTimeParseException e) {
                AlertaUtil.exibirAlerta(
                        Alert.AlertType.WARNING,
                        "Data Inválida",
                        "Informe uma data válida no formato DD/MM/AAAA."
                );
                return;
            }

            if (modeloEdicao == null) {

                Modelo novoModelo = new Modelo(
                        txtNome.getText(),
                        somenteNumeros(txtTelefone.getText()),
                        txtEmail.getText(),
                        dataNascimento
                );

                // 1. Valida e salva no banco imediatamente
                String senhaGerada = modeloService.cadastrar(novoModelo);

                // 2. Envia o e-mail em segundo plano sem travar a interface
                enviarEmailEmSegundoPlano(novoModelo, senhaGerada);

            } else {

                modeloEdicao.setNome(txtNome.getText());
                modeloEdicao.setTelefone(somenteNumeros(txtTelefone.getText()));
                modeloEdicao.setEmail(txtEmail.getText());
                modeloEdicao.setData_nascimento(dataNascimento);

                modeloService.atualizar(modeloEdicao);

                AlertaUtil.exibirAlerta(
                        Alert.AlertType.INFORMATION,
                        "Atualização Concluída",
                        "Os dados do modelo foram atualizados com sucesso."
                );

                fecharJanela();
            }

        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.WARNING,
                    "Dados Inválidos",
                    e.getMessage()
            );

        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(
                    Alert.AlertType.ERROR,
                    "Erro no Banco de Dados",
                    "Não foi possível salvar o modelo: " + e.getMessage()
            );
        }
    }

    private void enviarEmailEmSegundoPlano(Modelo modelo, String senhaGerada) {
        setFormularioBloqueado(true, "Enviando e-mail...");

        Task<Void> envioTask = new Task<>() {
            @Override
            protected Void call() {
                modeloService.enviarCredenciaisPorEmail(modelo, senhaGerada);
                return null;
            }
        };

        envioTask.setOnSucceeded(event -> {
            setFormularioBloqueado(false, "Salvar Modelo");

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.INFORMATION,
                    "Cadastro Concluído",
                    "Modelo cadastrado com sucesso! A senha provisória foi enviada para " + modelo.getEmail() + "."
            );

            fecharJanela();
        });

        envioTask.setOnFailed(event -> {
            setFormularioBloqueado(false, "Salvar Modelo");

            Throwable erro = envioTask.getException();

            String detalhe = (erro != null && erro.getMessage() != null)
                    ? erro.getMessage()
                    : "Falha desconhecida no SMTP.";

            AlertaUtil.exibirAlerta(
                    Alert.AlertType.WARNING,
                    "Modelo Salvo, mas Falha no E-mail",
                    "O cadastro foi salvo no banco, porém não foi possível enviar o e-mail:\n" + detalhe
            );

            fecharJanela();
        });

        Thread thread = new Thread(envioTask, "envio-email-modelo");
        thread.setDaemon(true);
        thread.start();
    }

    private void setFormularioBloqueado(boolean bloqueado, String textoBotao) {
        btnSalvar.setDisable(bloqueado);
        btnSalvar.setText(textoBotao);

        if (btnCancelar != null) {
            btnCancelar.setDisable(bloqueado);
        }

        txtNome.setDisable(bloqueado);
        txtTelefone.setDisable(bloqueado);
        txtEmail.setDisable(bloqueado);
        dpNascimento.setDisable(bloqueado);
    }

    @FXML
    private void onCancelarClick() {
        fecharJanela();
    }

    private void fecharJanela() {
        Stage stage = (Stage) txtNome.getScene().getWindow();
        stage.close();
    }

    private void configurarMascaras() {

        txtNome.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("[a-zA-ZÀ-ú ]*") ? change : null
        ));

        txtTelefone.setTextFormatter(new TextFormatter<>(change -> {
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
        }));
    }

    private void configurarDatePicker() {

        // Define o formato DD/MM/AAAA
        dpNascimento.setConverter(new StringConverter<LocalDate>() {

            @Override
            public String toString(LocalDate data) {
                return data == null ? "" : FORMATADOR_DATA.format(data);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) {
                    return null;
                }

                return LocalDate.parse(texto, FORMATADOR_DATA);
            }
        });

        // Aplica a máscara automática no campo de data
        dpNascimento.getEditor().setTextFormatter(
                new TextFormatter<String>(change -> {

                    if (!change.isContentChange()) {
                        return change;
                    }

                    // Bloqueia letras e caracteres especiais
                    String textoDigitado = change.getText();

                    for (char caractere : textoDigitado.toCharArray()) {
                        if (!Character.isDigit(caractere) && caractere != '/') {
                            return null;
                        }
                    }

                    // Recupera somente os números
                    String novoTexto = change.getControlNewText();
                    String digitos = novoTexto.replaceAll("\\D", "");

                    // Permite no máximo 8 números
                    if (digitos.length() > 8) {
                        return null;
                    }

                    // Formata automaticamente a data
                    String formatado = formatarData(digitos);

                    // Calcula a posição do cursor
                    int posicaoOriginal = change.getCaretPosition();

                    int posicaoSegura = Math.min(
                            posicaoOriginal,
                            novoTexto.length()
                    );

                    int quantidadeDigitos = (int) novoTexto
                            .substring(0, posicaoSegura)
                            .chars()
                            .filter(Character::isDigit)
                            .count();

                    int novaPosicao = calcularPosicaoCursor(
                            formatado,
                            quantidadeDigitos
                    );

                    // Atualiza o conteúdo do campo
                    change.setRange(0, change.getControlText().length());
                    change.setText(formatado);
                    change.setCaretPosition(novaPosicao);
                    change.setAnchor(novaPosicao);

                    return change;
                })
        );

        // Mantém o bloqueio de datas futuras no calendário
        dpNascimento.setDayCellFactory(picker -> new DateCell() {

            @Override
            public void updateItem(LocalDate data, boolean vazio) {
                super.updateItem(data, vazio);

                if (!vazio && data != null && data.isAfter(LocalDate.now())) {
                    setDisable(true);
                }
            }
        });
    }

    // Insere automaticamente as barras da data
    private String formatarData(String digitos) {

        if (digitos.length() <= 2) {
            return digitos;
        }

        if (digitos.length() <= 4) {
            return digitos.substring(0, 2) + "/" +
                    digitos.substring(2);
        }

        return digitos.substring(0, 2) + "/" +
                digitos.substring(2, 4) + "/" +
                digitos.substring(4);
    }

    // Mantém o cursor na posição correta durante a digitação
    private int calcularPosicaoCursor(String texto, int quantidadeDigitos) {

        if (quantidadeDigitos == 0) {
            return 0;
        }

        int encontrados = 0;

        for (int i = 0; i < texto.length(); i++) {

            if (Character.isDigit(texto.charAt(i))) {
                encontrados++;

                if (encontrados == quantidadeDigitos) {

                    int posicao = i + 1;

                    if (posicao < texto.length() && texto.charAt(posicao) == '/') {
                        posicao++;
                    }

                    return posicao;
                }
            }
        }

        return texto.length();
    }

    public static String formatarTelefone(String d) {
        if (d == null) return "";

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

    public static String somenteNumeros(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }
}
