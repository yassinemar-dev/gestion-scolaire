package com.gestionscolaire.service;

import com.gestionscolaire.dto.BulletinDto;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.PageSizeUnits;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Génère le bulletin en PDF A4 sur une seule page à partir d'un gabarit dédié
 * (sans flexbox ni grid), avec la police Inter embarquée.
 */
@Service
public class BulletinPdfService {

    private static final Logger log = LoggerFactory.getLogger(BulletinPdfService.class);

    private final TemplateEngine templateEngine;

    public BulletinPdfService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public byte[] generer(BulletinDto bulletin) {
        Context contexte = new Context(Locale.FRANCE);
        contexte.setVariable("bulletin", bulletin);
        String html = templateEngine.process("bulletins/document", contexte);

        try (ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            byte[] regular = police("Inter-Regular.ttf");
            byte[] semiBold = police("Inter-SemiBold.ttf");
            byte[] bold = police("Inter-Bold.ttf");

            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useDefaultPageSize(210f, 297f, PageSizeUnits.MM);
            builder.withProducer("Lycée Ibn Khaldoun");
            builder.withHtmlContent(html, null);
            builder.useFont(() -> new ByteArrayInputStream(regular), "Inter", 400, FontStyle.NORMAL, true);
            builder.useFont(() -> new ByteArrayInputStream(semiBold), "Inter", 600, FontStyle.NORMAL, true);
            builder.useFont(() -> new ByteArrayInputStream(bold), "Inter", 700, FontStyle.NORMAL, true);
            builder.toStream(sortie);
            builder.run();

            log.debug("Bulletin PDF généré pour {} ({} octets)", bulletin.getNomComplet(), sortie.size());
            return sortie.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de générer le bulletin PDF", exception);
        }
    }

    private byte[] police(String nom) throws IOException {
        return new ClassPathResource("static/fonts/" + nom).getInputStream().readAllBytes();
    }
}
