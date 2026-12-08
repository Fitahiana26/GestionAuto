package mg.rkmadagascar.gestionautomobile.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/** Mise en page simple d'un document A4 (titre, sections, lignes libellé/valeur, paragraphes). */
final class SalePdfWriter implements AutoCloseable {

    private static final float MARGIN = 50;
    private static final float TOP = 790;
    private static final float BOTTOM = 60;
    private static final float WIDTH = PDRectangle.A4.getWidth() - 2 * MARGIN;

    /** Montant en ariary, ex. « 70 000 000 Ar ». */
    static String amount(BigDecimal value) {
        return value == null ? "Non renseigné"
                : new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.FRANCE)).format(value) + " Ar";
    }

    private final PDDocument pdf = new PDDocument();
    private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private PDPageContentStream content;
    private float y;

    SalePdfWriter() throws IOException {
        newPage();
    }

    private void newPage() throws IOException {
        if (content != null) {
            content.close();
        }
        PDPage page = new PDPage(PDRectangle.A4);
        pdf.addPage(page);
        content = new PDPageContentStream(pdf, page);
        y = TOP;
    }

    private void ensureSpace(float needed) throws IOException {
        if (y - needed < BOTTOM) {
            newPage();
        }
    }

    void title(String text, String subtitle) throws IOException {
        text(text, MARGIN, y, bold, 20);
        y -= 22;
        if (subtitle != null) {
            text(subtitle, MARGIN, y, regular, 10);
            y -= 14;
        }
        line();
        y -= 16;
    }

    void section(String text) throws IOException {
        ensureSpace(60);
        y -= 6;
        text(text.toUpperCase(), MARGIN, y, bold, 11);
        y -= 5;
        line();
        y -= 15;
    }

    void row(String label, String value) throws IOException {
        List<String> wrapped = wrap(value, regular, 10, WIDTH - 150);
        ensureSpace(15f * wrapped.size());
        text(label, MARGIN, y, bold, 10);
        for (String part : wrapped) {
            text(part, MARGIN + 150, y, regular, 10);
            y -= 15;
        }
    }

    void paragraph(String value) throws IOException {
        for (String part : wrap(value, regular, 10, WIDTH)) {
            ensureSpace(15);
            text(part, MARGIN, y, regular, 10);
            y -= 15;
        }
    }

    void heading(String value) throws IOException {
        ensureSpace(30);
        y -= 4;
        text(value, MARGIN, y, bold, 10);
        y -= 16;
    }

    void space(float height) {
        y -= height;
    }

    /** Ligne à deux colonnes alignée à droite pour le montant (ex. total). */
    void total(String label, String value) throws IOException {
        ensureSpace(24);
        text(label, MARGIN, y, bold, 12);
        float valueWidth = width(value, bold, 12);
        text(value, MARGIN + WIDTH - valueWidth, y, bold, 12);
        y -= 20;
    }

    byte[] finish() throws IOException {
        content.close();
        content = null;
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            pdf.save(output);
            return output.toByteArray();
        }
    }

    @Override
    public void close() throws IOException {
        if (content != null) {
            content.close();
        }
        pdf.close();
    }

    private void line() throws IOException {
        content.moveTo(MARGIN, y);
        content.lineTo(MARGIN + WIDTH, y);
        content.stroke();
    }

    private void text(String value, float x, float yPos, PDType1Font font, float size) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, yPos);
        content.showText(clean(value, font));
        content.endText();
    }

    private float width(String value, PDType1Font font, float size) throws IOException {
        return font.getStringWidth(clean(value, font)) / 1000 * size;
    }

    private List<String> wrap(String value, PDType1Font font, float size, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : clean(value, font).split(" ")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (current.length() > 0 && width(candidate, font, size) > maxWidth) {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            } else {
                current.setLength(0);
                current.append(candidate);
            }
        }
        lines.add(current.toString());
        return lines;
    }

    /** Remplace les caractères que la police ne sait pas encoder (les accents français sont conservés). */
    private String clean(String value, PDType1Font font) {
        StringBuilder result = new StringBuilder();
        for (char c : (value == null ? "" : value).toCharArray()) {
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) {
                result.append(' ');
                continue;
            }
            try {
                font.encode(String.valueOf(c));
                result.append(c);
            } catch (IOException | IllegalArgumentException exception) {
                result.append('?');
            }
        }
        return result.toString();
    }
}
