package org.githubio.desktop_beleza.service;

import org.githubio.desktop_beleza.exception.DadosInvalidosException;
import org.githubio.desktop_beleza.model.Instrutor;
import org.githubio.desktop_beleza.model.Usuario;
import org.githubio.desktop_beleza.repository.PasswordResetTokenRepository;
import org.githubio.desktop_beleza.repository.UsuarioRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class UsuarioService {

    private static final Pattern EMAIL_INSTITUCIONAL =
            Pattern.compile("^[a-zA-Z0-9._%+-]+@df\\.senac\\.br$", Pattern.CASE_INSENSITIVE);

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int EXPIRACAO_OTP_MINUTOS = 10;

    private final UsuarioRepository usuarioRepository;
    private final PasswordResetTokenRepository tokenRepository;

    public UsuarioService() {
        this.usuarioRepository = new UsuarioRepository();
        this.tokenRepository = new PasswordResetTokenRepository();
    }

    public Instrutor autenticar(String email, String senha) throws DadosInvalidosException, SQLException {
        String emailLimpo = validarEmailInstitucional(email);

        if (senha == null || senha.isEmpty()) {
            throw new DadosInvalidosException("O campo senha está em branco. Por favor, insira a sua senha.");
        }
        if (contemEspaco(senha)) {
            throw new DadosInvalidosException("A senha não pode conter espaços em branco.");
        }

        Usuario usuario = usuarioRepository.buscarPorEmail(emailLimpo);
        if (usuario == null || usuario.getSenha() == null || !ENCODER.matches(senha, usuario.getSenha())) {
            throw new DadosInvalidosException("E-mail ou senha incorreto.");
        }

        if (usuario.getSituacao() == 'D') {
            throw new DadosInvalidosException("Esta conta de instrutor está desativada.");
        }

        if (!usuarioRepository.possuiRegistroInstrutor(usuario.getId_usuario())) {
            usuarioRepository.vincularComoInstrutor(usuario.getId_usuario());
        }

        Instrutor instrutor = usuarioRepository.buscarInstrutorPorEmail(emailLimpo);
        if (instrutor == null) {
            throw new DadosInvalidosException("Não foi possível carregar o perfil do instrutor.");
        }
        return instrutor;
    }

    public void cadastrarInstrutor(String nome, String email, String senha, String confirmarSenha)
            throws DadosInvalidosException, SQLException {
        String nomeLimpo = nome != null ? nome.trim().replaceAll("\\s+", " ") : "";
        if (nomeLimpo.isEmpty()) {
            throw new DadosInvalidosException("Informe o seu nome completo.");
        }
        if (nomeLimpo.length() < 3) {
            throw new DadosInvalidosException("O nome deve conter pelo menos 3 caracteres.");
        }

        String emailLimpo = validarEmailInstitucional(email);
        validarSenhaForte(senha, confirmarSenha);

        if (usuarioRepository.instrutorExistePorEmail(emailLimpo)) {
            throw new DadosInvalidosException("Já existe um instrutor cadastrado com este e-mail institucional.");
        }

        String senhaHash = ENCODER.encode(senha);
        usuarioRepository.cadastrarInstrutor(nomeLimpo, emailLimpo, senhaHash);
    }

    public Integer iniciarRecuperacaoSenha(String email) throws DadosInvalidosException, SQLException {
        String emailLimpo = validarEmailInstitucional(email);

        Instrutor instrutor = usuarioRepository.buscarInstrutorPorEmail(emailLimpo);
        if (instrutor == null || instrutor.getUsuario() == null) {
            return null;
        }

        return instrutor.getUsuario().getId_usuario();
    }

    public String gerarESalvarCodigoOtp(int idUsuario) throws DadosInvalidosException, SQLException {
        if (idUsuario <= 0) {
            throw new DadosInvalidosException("Usuário inválido para recuperação de senha.");
        }

        String codigoOtp = String.format("%06d", RANDOM.nextInt(1_000_000));
        tokenRepository.salvarCodigoOtp(idUsuario, codigoOtp, LocalDateTime.now().plusMinutes(EXPIRACAO_OTP_MINUTOS));
        return codigoOtp;
    }

    public void validarCodigoOtp(int idUsuario, String codigoDigitado) throws DadosInvalidosException, SQLException {
        String codigo = codigoDigitado != null ? codigoDigitado.trim() : "";
        if (codigo.isEmpty()) {
            throw new DadosInvalidosException("Por favor, informe o código recebido por e-mail.");
        }

        if (!tokenRepository.validarCodigoOtp(idUsuario, codigo)) {
            throw new DadosInvalidosException("O código digitado é incorreto ou já expirou.");
        }
    }

    public void redefinirSenha(int idUsuario, String novaSenha, String confirmarSenha)
            throws DadosInvalidosException, SQLException {
        if (idUsuario <= 0) {
            throw new DadosInvalidosException("Sessão de recuperação inválida. Solicite um novo código.");
        }

        validarSenhaForte(novaSenha, confirmarSenha);

        String senhaHash = ENCODER.encode(novaSenha);
        boolean atualizada = usuarioRepository.atualizarSenha(idUsuario, senhaHash);
        if (!atualizada) {
            throw new DadosInvalidosException("Não foi possível atualizar a senha do instrutor.");
        }

        tokenRepository.inativarTokensDoUsuario(idUsuario);
    }

    public String validarEmailInstitucional(String email) throws DadosInvalidosException {
        String emailLimpo = email != null ? email.replaceAll("\\s+", "") : "";
        if (emailLimpo.isEmpty()) {
            throw new DadosInvalidosException("O campo e-mail está em branco. Por favor, insira o seu e-mail.");
        }
        if (!EMAIL_INSTITUCIONAL.matcher(emailLimpo).matches()) {
            throw new DadosInvalidosException("O e-mail precisa ser do domínio institucional @df.senac.br.");
        }
        return emailLimpo;
    }

    public static boolean isSenhaForte(String senha) {
        return senha != null
                && senha.matches(".*[A-Z].*")
                && senha.matches(".*[a-z].*")
                && senha.matches(".*[0-9].*")
                && senha.matches(".*[^a-zA-Z0-9\\s].*");
    }

    private static boolean contemEspaco(String texto) {
        return texto != null && texto.chars().anyMatch(Character::isWhitespace);
    }

    private void validarSenhaForte(String senha, String confirmarSenha) throws DadosInvalidosException {
        if (senha == null || senha.isBlank() || confirmarSenha == null || confirmarSenha.isBlank()) {
            throw new DadosInvalidosException("Preencha a senha e a confirmação de senha.");
        }
        if (contemEspaco(senha) || contemEspaco(confirmarSenha)) {
            throw new DadosInvalidosException("A senha não pode conter espaços em branco.");
        }
        if (!isSenhaForte(senha)) {
            throw new DadosInvalidosException("A senha deve conter letra maiúscula, letra minúscula, número e caractere especial.");
        }
        if (!senha.equals(confirmarSenha)) {
            throw new DadosInvalidosException("As senhas informadas não coincidem.");
        }
    }
}