package com.elcrack.shop.identity.adapter.out.mail;

import com.elcrack.shop.identity.application.port.out.AccountNotifier;
import com.elcrack.shop.identity.domain.OneTimeToken.Purpose;
import com.elcrack.shop.identity.domain.User;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Envía después de confirmar la transacción y fuera de ella: un SMTP lento no retiene la base. */
@Component
class SmtpAccountNotifier implements AccountNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(SmtpAccountNotifier.class);

    private final JavaMailSender mail;
    private final MailProperties properties;
    private final TaskExecutor executor;

    SmtpAccountNotifier(JavaMailSender mail, MailProperties properties,
                        @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.mail = mail;
        this.properties = properties;
        this.executor = executor;
    }

    /** El token va en el fragmento: el navegador no lo envía al servidor ni queda en sus logs. */
    @Override
    public void sendPasswordReset(User user, String rawToken) {
        sendAfterCommit(user, "Restablece tu contraseña", """
                Hola:

                Recibimos una solicitud para cambiar tu contraseña. Abre este enlace para elegir una nueva:

                %s/restablecer#token=%s

                Vence en %d minutos y sirve una sola vez. Si no lo pediste, ignora este mensaje.
                """.formatted(properties.publicUrl(), rawToken, Purpose.PASSWORD_RESET.ttl().toMinutes()));
    }

    @Override
    public void sendNotice(User user, Notice notice) {
        String change = switch (notice) {
            case PASSWORD_CHANGED -> "Tu contraseña cambió y cerramos todas tus sesiones.";
            case MFA_ENABLED -> "Activaste el segundo factor de tu cuenta.";
            case MFA_DISABLED -> "Desactivaste el segundo factor de tu cuenta.";
        };
        sendAfterCommit(user, "Cambio de seguridad en tu cuenta", """
                Hola:

                %s

                Si no fuiste tú, cambia tu contraseña ahora: %s/recuperar
                """.formatted(change, properties.publicUrl()));
    }

    private void sendAfterCommit(User user, String subject, String text) {
        var message = new SimpleMailMessage();
        message.setFrom(properties.from());
        message.setTo(user.email().value());
        message.setSubject(subject);
        message.setText(text);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                executor.execute(() -> send(message, user.id()));
            }
        });
    }

    private void send(SimpleMailMessage message, UUID userId) {
        try {
            mail.send(message);
        } catch (MailException e) {
            // El detalle de la excepción puede incluir la dirección: solo se registra su tipo.
            LOG.error("No se pudo enviar un correo a user={}: {}", userId, e.getClass().getSimpleName());
        }
    }
}
