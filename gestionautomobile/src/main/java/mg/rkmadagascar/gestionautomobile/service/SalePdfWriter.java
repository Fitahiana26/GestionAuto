package mg.rkmadagascar.gestionautomobile.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Base64;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/** Mise en page simple d'un document A4 (titre, sections, lignes libellé/valeur, paragraphes). */
final class SalePdfWriter implements AutoCloseable {

    private static final float MARGIN = 50;
    private static final float TOP = 790;
    private static final float BOTTOM = 60;
    private static final float WIDTH = PDRectangle.A4.getWidth() - 2 * MARGIN;

    /** Montant en ariary, ex. « 70 000 000 Ar ». */
    static String amount(BigDecimal value) {
        return value == null ? "Non renseigné" : plainAmount(value) + " Ar";
    }

    /** Montant sans suffixe pour les colonnes où l'unité est déjà indiquée. */
    static String plainAmount(BigDecimal value) {
        return value == null ? "Non renseigné"
                : new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.FRANCE)).format(value);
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

    void header(
            String companyName,
            String companySubtitle,
            String documentLabel,
            String documentNumber,
            String documentDate,
            String documentReference,
            String logoData) throws IOException {
        ensureSpace(100);
        logo(MARGIN, y - 18, logoData);
        text(companyName, MARGIN + 55, y - 5, bold, 12);
        float subtitleY = y - 21;
        for (String subtitlePart : wrap(companySubtitle, regular, 8, 235)) {
            text(subtitlePart, MARGIN + 55, subtitleY, regular, 8);
            subtitleY -= 11;
        }

        float rightX = MARGIN + WIDTH - 175;
        text(documentLabel, rightX, y - 5, bold, 12);
        text("N° " + documentNumber, rightX, y - 21, regular, 9);
        text("Date : " + documentDate, rightX, y - 35, regular, 9);
        if (documentReference != null) {
            text(documentReference, rightX, y - 49, regular, 9);
        }

        y -= 68;
        line();
        y -= 18;
    }

    void centeredTitle(String title, String subtitle) throws IOException {
        ensureSpace(55);
        textCentered(title, MARGIN + WIDTH / 2, y, bold, 16);
        y -= 19;
        if (subtitle != null) {
            textCentered(subtitle, MARGIN + WIDTH / 2, y, regular, 9);
            y -= 14;
        }
        y -= 12;
    }

    void party(String label, String name, List<String> details) throws IOException {
        ensureSpace(75);
        text(label.toUpperCase(), MARGIN, y, bold, 10);
        y -= 16;
        text(name, MARGIN, y, bold, 10);
        y -= 16;
        for (String detail : details) {
            paragraph(detail);
        }
        y -= 8;
    }

    void parties(
            String leftLabel,
            String leftName,
            List<String> leftDetails,
            String rightLabel,
            String rightName,
            List<String> rightDetails) throws IOException {
        ensureSpace(95);
        float columnWidth = WIDTH / 2 - 10;
        float leftX = MARGIN;
        float rightX = MARGIN + WIDTH / 2 + 10;

        text(leftLabel.toUpperCase(), leftX, y, bold, 10);
        text(rightLabel.toUpperCase(), rightX, y, bold, 10);
        y -= 16;
        text(leftName, leftX, y, bold, 10);
        text(rightName, rightX, y, bold, 10);
        y -= 16;

        List<String> leftLines = wrappedDetails(leftDetails, columnWidth);
        List<String> rightLines = wrappedDetails(rightDetails, columnWidth);
        int lineCount = Math.max(leftLines.size(), rightLines.size());
        for (int index = 0; index < lineCount; index++) {
            if (index < leftLines.size()) {
                text(leftLines.get(index), leftX, y, regular, 9);
            }
            if (index < rightLines.size()) {
                text(rightLines.get(index), rightX, y, regular, 9);
            }
            y -= 14;
        }
        y -= 8;
    }

    void infoTable(List<String[]> rows) throws IOException {
        for (String[] row : rows) {
            List<String> wrapped = wrap(row[1], regular, 10, WIDTH - 170);
            float rowHeight = Math.max(24, wrapped.size() * 15 + 9);
            ensureSpace(rowHeight);
            fillRect(MARGIN, y - rowHeight + 1, WIDTH, rowHeight, 0.94f);
            content.addRect(MARGIN, y - rowHeight + 1, WIDTH, rowHeight);
            content.stroke();
            content.moveTo(MARGIN + 155, y);
            content.lineTo(MARGIN + 155, y - rowHeight + 1);
            content.stroke();

            text(row[0], MARGIN + 8, y - 16, bold, 10);
            float valueY = y - 16;
            for (String part : wrapped) {
                text(part, MARGIN + 165, valueY, regular, 10);
                valueY -= 15;
            }
            y -= rowHeight;
        }
    }

    void highlight(String label, String value) throws IOException {
        ensureSpace(50);
        fillRect(MARGIN, y - 43, WIDTH, 43, 0.94f);
        content.addRect(MARGIN, y - 43, WIDTH, 43);
        content.stroke();
        text(label, MARGIN + 12, y - 16, bold, 10);
        text(value, MARGIN + 12, y - 34, bold, 14);
        y -= 52;
    }

    void invoiceTable(String designation, String chassis, int quantity, String unitPrice, String amount)
            throws IOException {
        float[] widths = {25, 165, 105, 35, 80, 85};
        drawTableRow(
                List.of("N°", "Désignation du véhicule", "N° de série (chassis)", "Qté", "Prix unitaire (Ar)", "Montant (Ar)"),
                widths,
                35,
                true);
        drawTableRow(
                List.of("1", designation, chassis, String.valueOf(quantity), unitPrice, amount),
                widths,
                52,
                false);
    }

    void totals(List<String[]> rows) throws IOException {
        ensureSpace(rows.size() * 22 + 10);
        float blockWidth = 260;
        float blockX = MARGIN + WIDTH - blockWidth;
        for (int index = 0; index < rows.size(); index++) {
            String[] row = rows.get(index);
            boolean last = index == rows.size() - 1;
            if (last) {
                fillRect(blockX, y - 20, blockWidth, 22, 0.94f);
            }
            text(row[0], blockX + 8, y - 15, bold, 10);
            float valueWidth = width(row[1], bold, 10);
            text(row[1], blockX + blockWidth - valueWidth - 8, y - 15, bold, 10);
            y -= 22;
        }
        y -= 8;
    }

    void amountWords(String text) throws IOException {
        ensureSpace(45);
        text("Arrêté la présente facture à la somme de :", MARGIN, y, bold, 10);
        y -= 16;
        paragraph(text);
        y -= 10;
    }

    void conditions(List<String> conditions) throws IOException {
        section("CONDITIONS");
        for (String condition : conditions) {
            paragraph("• " + condition);
        }
    }

    void signatures(String leftLabel, String rightLabel) throws IOException {
        ensureSpace(95);
        y -= 20;
        text(leftLabel.toUpperCase(), MARGIN, y, bold, 10);
        text(rightLabel.toUpperCase(), MARGIN + WIDTH / 2 + 10, y, bold, 10);
        y -= 55;
        content.moveTo(MARGIN, y);
        content.lineTo(MARGIN + WIDTH / 2 - 20, y);
        content.stroke();
        content.moveTo(MARGIN + WIDTH / 2 + 10, y);
        content.lineTo(MARGIN + WIDTH, y);
        content.stroke();
        y -= 12;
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

    private void logo(float x, float yPos, String logoData) throws IOException {
        try {
            byte[] imageBytes = decodeLogo(logoData);
            if (imageBytes != null) {
                PDImageXObject image = PDImageXObject.createFromByteArray(pdf, imageBytes, "logo");
                content.drawImage(image, x - 18, yPos - 18, 36, 36);
                return;
            }
        } catch (IllegalArgumentException | IOException exception) {
            // Repli sur le logo RK si l'image configurée est invalide ou non prise en charge.
        }

        float radius = 18;
        content.moveTo(x + radius, yPos);
        content.curveTo(x + radius, yPos + radius * 0.552f, x + radius * 0.552f, yPos + radius,
                x, yPos + radius);
        content.curveTo(x - radius * 0.552f, yPos + radius, x - radius, yPos + radius * 0.552f,
                x - radius, yPos);
        content.curveTo(x - radius, yPos - radius * 0.552f, x - radius * 0.552f, yPos - radius,
                x, yPos - radius);
        content.curveTo(x + radius * 0.552f, yPos - radius, x + radius, yPos - radius * 0.552f,
                x + radius, yPos);
        content.stroke();
        text("RK", x - 11, yPos - 5, bold, 12);
    }

    private byte[] decodeLogo(String logoData) {
        if (logoData == null || !logoData.contains(",")) {
            return null;
        }
        String base64 = logoData.substring(logoData.indexOf(',') + 1);
        return Base64.getDecoder().decode(base64);
    }

    private void textCentered(String value, float x, float yPos, PDType1Font font, float size)
            throws IOException {
        float valueWidth = width(value, font, size);
        text(value, x - valueWidth / 2, yPos, font, size);
    }

    private void fillRect(float x, float yPos, float rectWidth, float rectHeight, float gray)
            throws IOException {
        content.setNonStrokingColor(gray);
        content.addRect(x, yPos, rectWidth, rectHeight);
        content.fill();
        content.setNonStrokingColor(0);
    }

    private List<String> wrappedDetails(List<String> details, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String detail : details) {
            lines.addAll(wrap(detail, regular, 9, maxWidth));
        }
        return lines;
    }

    private void drawTableRow(
            List<String> values,
            float[] widths,
            float rowHeight,
            boolean header) throws IOException {
        ensureSpace(rowHeight);
        float x = MARGIN;
        if (header) {
            fillRect(MARGIN, y - rowHeight, WIDTH, rowHeight, 0.94f);
        }
        for (int index = 0; index < values.size(); index++) {
            content.addRect(x, y - rowHeight, widths[index], rowHeight);
            content.stroke();
            PDType1Font font = header ? bold : regular;
            float fontSize = header ? 8 : 9;
            float textY = y - (header ? 14 : 18);
            for (String line : wrap(values.get(index), font, fontSize, widths[index] - 10)) {
                text(line, x + 5, textY, font, fontSize);
                textY -= header ? 11 : 12;
            }
            x += widths[index];
        }
        y -= rowHeight;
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
