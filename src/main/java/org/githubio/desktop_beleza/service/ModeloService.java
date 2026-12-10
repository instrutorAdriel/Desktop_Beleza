package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Modelo;
import org.githubio.desktop_beleza.repository.ModeloRepository;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ModeloService {

    private static final String CARACTERES_ESPECIAIS = "!@#$%&*";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ModeloRepository repository;

    public ModeloService() {
        this.repository = new ModeloRepository();
    }

    public List<Modelo> listarTodos() throws SQLException {
        return repository.listarTodos();
    }

    public List<Modelo> buscar(String termo) throws SQLException {
        if (termo == null || termo.trim().isEmpty()) {
            return repository.listarTodos();
        }
        return repository.buscarPorNomeOuEmail(termo.trim());
    }

    public String cadastrar(Modelo modelo) throws DadosInvalidosException, SQLException {
        validarModelo(modelo);

        if (repository.existeModeloComEmail(modelo.getEmail(), null)) {
            throw new DadosInvalidosException("Já existe um modelo cadastrado com este e-mail.");
        }

        String senhaGerada = gerarSenhaInicial(modelo.getData_nascimento());
        String senhaHash = BCrypt.hashpw(senhaGerada, BCrypt.gensalt());

        repository.cadastrar(modelo, senhaHash);
        return senhaGerada;
    }

    public void enviarCredenciaisPorEmail(Modelo modelo, String senhaGerada) {
        EmailService emailService = new EmailService();
        emailService.enviarCredenciaisModelo(modelo.getEmail(), modelo.getNome(), senhaGerada);
    }

    public void atualizar(Modelo modelo) throws DadosInvalidosException, SQLException {
        if (modelo.getId() <= 0) {
            throw new DadosInvalidosException("Modelo inválido para atualização.");
        }

        validarModelo(modelo);

        if (repository.existeModeloComEmail(modelo.getEmail(), modelo.getId())) {
            throw new DadosInvalidosException("Já existe outro modelo cadastrado com este e-mail.");
        }

        repository.atualizar(modelo);
    }

    public void excluir(int idModelo) throws DadosInvalidosException, SQLException {
        if (idModelo <= 0) {
            throw new DadosInvalidosException("Identificador de modelo inválido.");
        }

        if (repository.possuiAgendamentos(idModelo)) {
            throw new DadosInvalidosException("Este modelo possui agendamentos vinculados e não pode ser excluído.");
        }

        repository.excluir(idModelo);
    }

    /**
     * Gera a senha no padrão: ano atual + data de nascimento (ddMMyyyy) + 3 caracteres especiais.
     * Exemplo: 202615041998!@#
     */
    public String gerarSenhaInicial(LocalDate dataNascimento) {
        int anoAtual = LocalDate.now().getYear();
        String dataFormatada = dataNascimento.format(DateTimeFormatter.ofPattern("ddMMyyyy"));

        StringBuilder especiais = new StringBuilder(3);
        for (int i = 0; i < 3; i++) {
            int idx = RANDOM.nextInt(CARACTERES_ESPECIAIS.length());
            especiais.append(CARACTERES_ESPECIAIS.charAt(idx));
        }

        return anoAtual + dataFormatada + especiais;
    }

    private void validarModelo(Modelo modelo) throws DadosInvalidosException {
        if (modelo == null) {
            throw new DadosInvalidosException("Os dados do modelo não foram informados.");
        }

        String nome = modelo.getNome() != null ? modelo.getNome().trim() : "";
        if (nome.isEmpty()) {
            throw new DadosInvalidosException("O nome do modelo é obrigatório.");
        }
        if (nome.length() < 3) {
            throw new DadosInvalidosException("O nome do modelo deve conter pelo menos 3 caracteres.");
        }
        modelo.setNome(nome);

        String telefoneLimpo = modelo.getTelefone() != null ? modelo.getTelefone().replaceAll("\\D", "") : "";
        if (telefoneLimpo.length() != 11) {
            throw new DadosInvalidosException("O telefone deve conter exatamente 11 dígitos (DDD + número).");
        }
        modelo.setTelefone(telefoneLimpo);

        String email = modelo.getEmail() != null ? modelo.getEmail().trim() : "";
        if (email.isEmpty() || !email.matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
            throw new DadosInvalidosException("Por favor, insira um endereço de e-mail válido.");
        }
        modelo.setEmail(email);

        LocalDate nascimento = modelo.getData_nascimento();
        if (nascimento == null) {
            throw new DadosInvalidosException("A data de nascimento é obrigatória.");
        }
        if (nascimento.isAfter(LocalDate.now())) {
            throw new DadosInvalidosException("A data de nascimento não pode ser maior que a data atual.");
        }
    }

    public List<Modelo> filtrar(List<Modelo> modelos, String termoBusca, String faixaEtaria, Integer mesAniversario) {
        if (modelos == null || modelos.isEmpty()) {
            return List.of();
        }

        String termo = termoBusca != null ? termoBusca.trim().toLowerCase() : "";
        String termoNumerico = termo.replaceAll("\\D", "");
        LocalDate hoje = LocalDate.now();

        return modelos.stream()
                .filter(modelo -> correspondeAoTermo(modelo, termo, termoNumerico))
                .filter(modelo -> correspondeAFaixaEtaria(modelo.getData_nascimento(), faixaEtaria, hoje))
                .filter(modelo -> correspondeAoMes(modelo.getData_nascimento(), mesAniversario))
                .toList();
    }

    private boolean correspondeAoTermo(Modelo modelo, String termo, String termoNumerico) {
        if (termo.isEmpty()) {
            return true;
        }

        boolean bateNome = modelo.getNome() != null && modelo.getNome().toLowerCase().contains(termo);
        boolean bateEmail = modelo.getEmail() != null && modelo.getEmail().toLowerCase().contains(termo);
        boolean bateTelefone = false;

        if (modelo.getTelefone() != null) {
            String telLimpo = modelo.getTelefone().replaceAll("\\D", "");
            bateTelefone = modelo.getTelefone().toLowerCase().contains(termo)
                    || (!termoNumerico.isEmpty() && telLimpo.contains(termoNumerico));
        }

        return bateNome || bateEmail || bateTelefone;
    }

    private boolean correspondeAFaixaEtaria(LocalDate nascimento, String faixaEtaria, LocalDate hoje) {
        if (faixaEtaria == null || faixaEtaria.isBlank() || "Todas as idades".equals(faixaEtaria)) {
            return true;
        }
        if (nascimento == null) {
            return false;
        }

        int idade = Period.between(nascimento, hoje).getYears();
        return switch (faixaEtaria) {
            case "Menor de 18 anos" -> idade < 18;
            case "18 a 29 anos" -> idade >= 18 && idade <= 29;
            case "30 a 49 anos" -> idade >= 30 && idade <= 49;
            case "50 anos ou mais" -> idade >= 50;
            default -> true;
        };
    }

    private boolean correspondeAoMes(LocalDate nascimento, Integer mesAniversario) {
        if (mesAniversario == null || mesAniversario <= 0) {
            return true;
        }
        return nascimento != null && nascimento.getMonthValue() == mesAniversario;
    }
}