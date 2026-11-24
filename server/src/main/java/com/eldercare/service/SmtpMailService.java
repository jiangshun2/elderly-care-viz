package com.eldercare.service;

import com.eldercare.common.BizException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 注册验证码邮件发送。
 *
 * SMTP 配置全部来自环境变量，仓库内不保存主机、发件邮箱或授权码：
 *   SMTP_HOST      SMTP 主机（QQ 邮箱：smtp.qq.com）
 *   SMTP_PORT      SMTP 端口（QQ 邮箱 SSL 用 465）
 *   SMTP_USERNAME  发件邮箱账号
 *   SMTP_PASSWORD  邮箱授权码（不是登录密码）
 *   SMTP_FROM      可选，默认与 SMTP_USERNAME 相同
 *   SMTP_SSL       可选，默认 true；端口 587 时可设为 false 使用 STARTTLS
 * 缺少必需配置时抛出 503 业务异常，避免静默失败。
 */
@Service
public class SmtpMailService {

    private static final Logger log = LoggerFactory.getLogger(SmtpMailService.class);
    private static final int TIMEOUT_MILLIS = 10_000;

    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String from;
    private final boolean sslEnabled;

    public SmtpMailService(@Value("${SMTP_HOST:}") String host,
                           @Value("${SMTP_PORT:465}") int port,
                           @Value("${SMTP_USERNAME:}") String username,
                           @Value("${SMTP_PASSWORD:}") String password,
                           @Value("${SMTP_FROM:}") String from,
                           @Value("${SMTP_SSL:true}") boolean sslEnabled) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.from = from;
        this.sslEnabled = sslEnabled;
    }

    public void sendVerificationCode(String to, String code) {
        List<String> missing = new ArrayList<>();
        if (isBlank(host)) missing.add("SMTP_HOST");
        if (isBlank(username)) missing.add("SMTP_USERNAME");
        if (isBlank(password)) missing.add("SMTP_PASSWORD");
        if (!missing.isEmpty()) {
            throw new BizException(503, "邮件服务未配置（缺少环境变量：" + String.join("、", missing)
                    + "）。QQ 邮箱请使用 SMTP_HOST=smtp.qq.com、SMTP_PORT=465，并填写 SMTP_PASSWORD 为邮箱授权码。");
        }

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setUsername(username);
        sender.setPassword(password);
        sender.setDefaultEncoding("UTF-8");
        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", String.valueOf(sslEnabled));
        props.put("mail.smtp.starttls.enable", String.valueOf(!sslEnabled));
        props.put("mail.smtp.connectiontimeout", String.valueOf(TIMEOUT_MILLIS));
        props.put("mail.smtp.timeout", String.valueOf(TIMEOUT_MILLIS));
        props.put("mail.smtp.writetimeout", String.valueOf(TIMEOUT_MILLIS));

        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(isBlank(from) ? username : from.trim());
            helper.setTo(to);
            helper.setSubject("【社区养老服务平台】注册验证码");
            helper.setText("您正在注册社区养老服务平台账号，验证码：" + code
                    + "，5 分钟内有效。请勿将验证码泄露给他人。如非本人操作请忽略本邮件。", false);
            sender.send(message);
            log.info("注册验证码已发送：{}", maskEmail(to));
        } catch (MailException | jakarta.mail.MessagingException e) {
            log.warn("注册验证码邮件发送失败 {}：{}", maskEmail(to), e.getMessage());
            throw new BizException(503, "验证码邮件发送失败，请稍后重试；若持续失败请联系管理员检查 SMTP 配置");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***";
        return email.charAt(0) + "***" + email.substring(at);
    }
}
