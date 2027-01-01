package ma.mundiapolis.statementservice.controller;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import ma.mundiapolis.statementservice.domain.Statement;
import ma.mundiapolis.statementservice.domain.StatementLine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
class StatementPdf {

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
    private static final Font BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font TEXT = FontFactory.getFont(FontFactory.HELVETICA, 10);

    private final DateTimeFormatter dates;

    StatementPdf(@Value("${ebank.zone}") ZoneId zone) {
        this.dates = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(zone);
    }

    byte[] render(Statement s) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4);
        PdfWriter.getInstance(document, out);
        document.open();
        document.add(new Paragraph("E-Bank - Relevé de compte", TITLE));
        document.add(new Paragraph("Période : " + s.getMonth(), TEXT));
        document.add(new Paragraph("Compte : " + s.getAccountId() + " (" + s.getAccountType() + ")", TEXT));
        document.add(new Paragraph("Généré le " + dates.format(s.getGeneratedAt()), TEXT));

        PdfPTable table = new PdfPTable(new float[]{2, 5, 2, 2});
        table.setWidthPercentage(100);
        table.setSpacingBefore(18);
        row(table, BOLD, "Date", "Libellé", "Débit", "Crédit");
        row(table, BOLD, "", "Solde d'ouverture", "", money(s.getOpeningBalance()));
        for (StatementLine line : s.getLines()) {
            row(table, TEXT, dates.format(line.date()), line.label(), amount(line.debit()), amount(line.credit()));
        }
        row(table, BOLD, "", "Totaux", money(s.getTotalDebits()), money(s.getTotalCredits()));
        row(table, BOLD, "", "Solde de clôture", "", money(s.getClosingBalance()));
        document.add(table);
        document.add(new Paragraph("Montants en MAD. Document de démonstration, données fictives.", TEXT));
        document.close();
        return out.toByteArray();
    }

    private static void row(PdfPTable table, Font font, String... values) {
        for (int i = 0; i < values.length; i++) {
            PdfPCell cell = new PdfPCell(new Phrase(values[i], font));
            cell.setPadding(5);
            if (i >= 2) cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            table.addCell(cell);
        }
    }

    private static String amount(BigDecimal value) { return value.signum() == 0 ? "" : money(value); }

    private static String money(BigDecimal value) { return String.format(java.util.Locale.US, "%,.2f", value).replace(',', ' '); }
}
