package org.githubio.desktop_beleza.controller.forms;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.service.ModeloService;
import org.githubio.desktop_beleza.util.AlertaUtil;

import java.sql.SQLException;
import java.time.LocalDate;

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
            if (modeloEdicao == null) {
                Modelo novoModelo = new Modelo(
                        txtNome.getText(),
                        somenteNumeros(txtTelefone.getText()),
                        txtEmail.getText(),
                        dpNascimento.getValue()
                );

                // 1. Valida e salva no banco imediatamente
                String senhaGerada = modeloService.cadastrar(novoModelo);

                // 2. Envia o e-mail em segundo plano sem travar a interface
                enviarEmailEmSegundoPlano(novoModelo, senhaGerada);
            } else {
                modeloEdicao.setNome(txtNome.getText());
                modeloEdicao.setTelefone(somenteNumeros(txtTelefone.getText()));
                modeloEdicao.setEmail(txtEmail.getText());
                modeloEdicao.setData_nascimento(dpNascimento.getValue());

                modeloService.atualizar(modeloEdicao);
                AlertaUtil.exibirAlerta(
                        Alert.AlertType.INFORMATION,
                        "Atualização Concluída",
                        "Os dados do modelo foram atualizados com sucesso."
                );
                fecharJanela();
            }
        } catch (DadosInvalidosException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.WARNING, "Dados Inválidos", e.getMessage());
        } catch (SQLException e) {
            AlertaUtil.exibirAlerta(Alert.AlertType.ERROR, "Erro no Banco de Dados", "Não foi possível salvar o modelo: " + e.getMessage());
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
            String detalhe = (erro != null && erro.getMessage() != null) ? erro.getMessage() : "Falha desconhecida no SMTP.";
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