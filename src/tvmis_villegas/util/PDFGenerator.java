package tvmis_villegas.util;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;

/**
 * Pure-Java A4 PDF 1.4 document generator for Digital T.O.P. permits and
 * TVMIS apprehension summary reports (no external PDF dependencies required).
 */
public final class PDFGenerator {

    private static final int PAGE_WIDTH = 595;  // A4 width in points
    private static final int PAGE_HEIGHT = 842; // A4 height in points

    private PDFGenerator() {}

    /** Exports an official A4 Digital Temporary Operator's Permit (T.O.P.) PDF. */
    public static void exportTopPdf(File targetFile,
                                    String topNumber,
                                    String dateIssued,
                                    String status,
                                    String violatorId,
                                    String violatorName,
                                    String licenseNo,
                                    String violatorAddress,
                                    String vehicleId,
                                    String plateNo,
                                    String vehicleType,
                                    String makeModel,
                                    String bodyColorYear,
                                    String engineNo,
                                    String chassisNo,
                                    String mvFileNo,
                                    String fuelClass,
                                    String apprehensionId,
                                    String violationType,
                                    String offenseNo,
                                    String fineAmount,
                                    String apprehensionDateTime,
                                    String location,
                                    String officerName,
                                    String officerId,
                                    String officerPosition,
                                    String employeeNumber,
                                    String ltoOffice,
                                    String remarks) throws IOException {

        StringBuilder cs = new StringBuilder();

        // Outer border
        cs.append("0.043 0.106 0.169 RG 1.5 w 32 32 531 778 re S\n");
        // Navy header banner
        cs.append("0.043 0.106 0.169 rg 32 728 531 82 re f\n");
        // Gold accent stripe under header
        cs.append("0.988 0.820 0.086 rg 32 724 531 4 re f\n");

        // Header text (white)
        addText(cs, "F2", 9, 46, 792, 1, 1, 1, "REPUBLIC OF THE PHILIPPINES");
        addText(cs, "F2", 11, 46, 777, 1, 1, 1, "DEPARTMENT OF TRANSPORTATION  |  LAND TRANSPORTATION OFFICE");
        addText(cs, "F1", 9, 46, 763, 0.78, 0.85, 0.94, "Regional Office No. XI - Davao Region (TVMIS Official Portal)");
        addText(cs, "F2", 13, 46, 742, 0.988, 0.820, 0.086, "TEMPORARY OPERATOR'S PERMIT (DIGITAL T.O.P.)");

        // T.O.P. Ref Box
        cs.append("0.97 0.98 0.99 rg 380 738 170 62 re f\n");
        cs.append("0.88 0.91 0.94 RG 0.8 w 380 738 170 62 re S\n");
        addText(cs, "F2", 8, 390, 785, 0.39, 0.45, 0.55, "T.O.P. REFERENCE NO.");
        addText(cs, "F2", 11, 390, 770, 0.808, 0.067, 0.149, safe(topNumber));
        addText(cs, "F1", 8, 390, 756, 0.20, 0.25, 0.33, "Issued: " + safe(dateIssued));
        addText(cs, "F2", 8, 390, 744, 0.086, 0.306, 0.604, "Status: " + safe(status));

        int y = 702;

        // Section 1: Violator
        y = drawSectionHeader(cs, y, "SECTION 1 - VIOLATOR / DRIVER INFORMATION");
        y = drawFieldPair(cs, y, "Violator ID", safe(violatorId), "Driver's License No.", safe(licenseNo));
        y = drawFieldPair(cs, y, "Full Name", safe(violatorName), "Complete Address", truncate(safe(violatorAddress), 46));
        y -= 10;

        // Section 2: Vehicle
        y = drawSectionHeader(cs, y, "SECTION 2 - MOTOR VEHICLE INFORMATION");
        y = drawFieldPair(cs, y, "Vehicle ID", safe(vehicleId), "Plate Number", safe(plateNo));
        y = drawFieldPair(cs, y, "Vehicle Type", safe(vehicleType), "Make / Model", safe(makeModel));
        y = drawFieldPair(cs, y, "Body / Color / Year", safe(bodyColorYear), "MV File Number", safe(mvFileNo));
        y = drawFieldPair(cs, y, "Engine Number", safe(engineNo), "Chassis Number", safe(chassisNo));
        y = drawFieldPair(cs, y, "Fuel / Classification", safe(fuelClass), "", "");
        y -= 10;

        // Section 3: Apprehension & Violation
        y = drawSectionHeader(cs, y, "SECTION 3 - APPREHENSION & TRAFFIC VIOLATION DETAILS");
        y = drawFieldPair(cs, y, "Apprehension ID", safe(apprehensionId), "Offense Number", safe(offenseNo));
        y = drawFieldPair(cs, y, "Violation Type", truncate(safe(violationType), 46), "Official Fine Amount", safe(fineAmount));
        y = drawFieldPair(cs, y, "Date & Time", safe(apprehensionDateTime), "Apprehension Location", truncate(safe(location), 46));
        y = drawFieldPair(cs, y, "LTO Region XI Office", truncate(safe(ltoOffice), 46), "Personnel ID / Position", safe(officerId) + " - " + safe(officerPosition));
        y = drawFieldPair(cs, y, "Apprehending Officer", safe(officerName), "Employee ID No.", safe(employeeNumber));
        y = drawFieldPair(cs, y, "Remarks", truncate(safe(remarks), 46), "", "");
        y -= 28;

        // Signatures
        cs.append("0.39 0.45 0.55 RG 0.8 w 56 " + y + " m 256 " + y + " l S\n");
        cs.append("0.39 0.45 0.55 RG 0.8 w 339 " + y + " m 539 " + y + " l S\n");
        addText(cs, "F2", 9, 56, y + 6, 0.12, 0.16, 0.23, safe(officerName));
        addText(cs, "F2", 9, 339, y + 6, 0.12, 0.16, 0.23, safe(violatorName));
        addText(cs, "F1", 8, 56, y - 12, 0.39, 0.45, 0.55, "Apprehending LTO Officer (Signature Over Printed Name)");
        addText(cs, "F1", 8, 339, y - 12, 0.39, 0.45, 0.55, "Receiving Driver / Violator (Signature Over Printed Name)");

        // Footer disclaimer
        cs.append("0.94 0.96 0.98 rg 42 42 511 46 re f\n");
        cs.append("0.88 0.91 0.94 RG 0.6 w 42 42 511 46 re S\n");
        addText(cs, "F2", 8, 50, 74, 0.12, 0.16, 0.23, "OFFICIAL SYSTEM NOTICE (LTO REGION XI - TVMIS):");
        addText(cs, "F1", 7, 50, 62, 0.30, 0.35, 0.43,
                "This Digital T.O.P. is generated solely for authorized LTO Region XI apprehension recordkeeping and citation.");
        addText(cs, "F1", 7, 50, 51, 0.30, 0.35, 0.43,
                "TVMIS does not collect or process payments; settlement must be made through authorized LTO / official channels.");

        List<String> pages = new ArrayList<>();
        pages.add(cs.toString());
        writePdfPages(targetFile, pages);
    }

    /** Exports filtered apprehension & T.O.P. records as a multi-page A4 PDF report. */
    public static void exportApprehensionReportPdf(File targetFile, String reportTitle,
                                                   String subtitle, List<ViolationSummary> rows) throws IOException {
        List<String> pages = new ArrayList<>();
        int rowHeight = 16;
        int startY = 710;
        int minY = 60;
        int maxRowsPerPage = (startY - minY) / rowHeight;

        int total = rows.size();
        int pageCount = Math.max(1, (int) Math.ceil((double) total / maxRowsPerPage));

        for (int p = 0; p < pageCount; p++) {
            StringBuilder cs = new StringBuilder();
            cs.append("0.043 0.106 0.169 rg 30 760 535 52 re f\n");
            addText(cs, "F2", 12, 42, 792, 1, 1, 1, safe(reportTitle));
            addText(cs, "F1", 8, 42, 774, 0.80, 0.87, 0.95, safe(subtitle) + "   |   Page " + (p + 1) + " of " + pageCount);

            // Table header
            int y = 735;
            cs.append("0.086 0.306 0.604 rg 30 " + (y - 4) + " 535 18 re f\n");
            addText(cs, "F2", 7, 34, y + 2, 1, 1, 1, "APP ID");
            addText(cs, "F2", 7, 70, y + 2, 1, 1, 1, "T.O.P. NO.");
            addText(cs, "F2", 7, 152, y + 2, 1, 1, 1, "VIOLATOR");
            addText(cs, "F2", 7, 250, y + 2, 1, 1, 1, "PLATE");
            addText(cs, "F2", 7, 304, y + 2, 1, 1, 1, "VIOLATION");
            addText(cs, "F2", 7, 422, y + 2, 1, 1, 1, "OFF#");
            addText(cs, "F2", 7, 448, y + 2, 1, 1, 1, "FINE");
            addText(cs, "F2", 7, 502, y + 2, 1, 1, 1, "STATUS");

            y -= 20;
            int from = p * maxRowsPerPage;
            int to = Math.min(total, from + maxRowsPerPage);
            for (int i = from; i < to; i++) {
                ViolationSummary s = rows.get(i);
                if (i % 2 == 1) {
                    cs.append("0.96 0.97 0.99 rg 30 " + (y - 4) + " 535 15 re f\n");
                }
                addText(cs, "F1", 7, 34, y, 0.12, 0.16, 0.23, String.valueOf(s.violationId));
                addText(cs, "F1", 7, 70, y, 0.12, 0.16, 0.23, truncate(safe(s.topNumber != null ? s.topNumber : "-"), 16));
                addText(cs, "F1", 7, 152, y, 0.12, 0.16, 0.23, truncate(safe(s.violatorName), 20));
                addText(cs, "F1", 7, 250, y, 0.12, 0.16, 0.23, truncate(safe(s.plateNumber != null ? s.plateNumber : "-"), 10));
                addText(cs, "F1", 7, 304, y, 0.12, 0.16, 0.23, truncate(safe(s.typeDescription), 24));
                addText(cs, "F1", 7, 426, y, 0.12, 0.16, 0.23, String.valueOf(s.offenseNumber));
                addText(cs, "F1", 7, 448, y, 0.12, 0.16, 0.23, String.format("PHP %.2f", s.fineAmount));
                addText(cs, "F2", 7, 502, y, 0.086, 0.306, 0.604, truncate(safe(s.recordStatus != null ? s.recordStatus : s.paymentStatus), 10));
                y -= rowHeight;
            }

            if (total == 0) {
                addText(cs, "F1", 9, 42, y, 0.4, 0.45, 0.55, "No apprehension records matched the selected criteria.");
            }
            addText(cs, "F1", 7, 30, 32, 0.45, 0.50, 0.58,
                    "Generated by LTO Region XI TVMIS  |  Total Records: " + total);
            pages.add(cs.toString());
        }
        writePdfPages(targetFile, pages);
    }

    private static int drawSectionHeader(StringBuilder cs, int y, String title) {
        cs.append("0.086 0.306 0.604 rg 42 " + (y - 4) + " 511 18 re f\n");
        addText(cs, "F2", 9, 50, y + 1, 1, 1, 1, title);
        return y - 22;
    }

    private static int drawFieldPair(StringBuilder cs, int y, String label1, String val1, String label2, String val2) {
        addText(cs, "F2", 7, 50, y, 0.39, 0.45, 0.55, label1.toUpperCase());
        addText(cs, "F1", 9, 50, y - 11, 0.08, 0.12, 0.20, val1);
        if (!label2.isEmpty()) {
            addText(cs, "F2", 7, 310, y, 0.39, 0.45, 0.55, label2.toUpperCase());
            addText(cs, "F1", 9, 310, y - 11, 0.08, 0.12, 0.20, val2);
        }
        cs.append("0.90 0.92 0.95 RG 0.4 w 48 " + (y - 16) + " m 547 " + (y - 16) + " l S\n");
        return y - 28;
    }

    private static void addText(StringBuilder cs, String font, int size, int x, int y,
                                double r, double g, double b, String text) {
        cs.append(String.format("%.3f %.3f %.3f rg ", r, g, b));
        cs.append("BT /").append(font).append(" ").append(size).append(" Tf ")
          .append(x).append(" ").append(y).append(" Td (")
          .append(escapePdf(text)).append(") Tj ET\n");
    }

    private static String escapePdf(String text) {
        if (text == null) return "";
        // Convert peso sign and non-ASCII safely for standard Type1 Helvetica
        String ascii = text.replace("₱", "PHP ").replace("–", "-").replace("—", "-").replace("•", "|");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ascii.length(); i++) {
            char c = ascii.charAt(i);
            if (c == '(' || c == ')' || c == '\\') sb.append('\\').append(c);
            else if (c >= 32 && c <= 126) sb.append(c);
            else sb.append(' ');
        }
        return sb.toString();
    }

    private static String safe(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s.trim();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "-";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 3)) + "...";
    }

    private static void writePdfPages(File file, List<String> pageStreams) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        writeAscii(out, "%PDF-1.4\n");

        // Obj 1: Catalog
        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        // Obj 2: Pages
        int firstPageObj = 5;
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageStreams.size(); i++) {
            kids.append(firstPageObj + i * 2).append(" 0 R ");
        }
        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [ " + kids + "] /Count " + pageStreams.size() + " >>\nendobj\n");

        // Obj 3 & 4: Fonts (Helvetica & Helvetica-Bold)
        offsets.add(out.size());
        writeAscii(out, "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");
        offsets.add(out.size());
        writeAscii(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        for (int i = 0; i < pageStreams.size(); i++) {
            int pageObj = firstPageObj + i * 2;
            int contentObj = pageObj + 1;
            byte[] streamBytes = pageStreams.get(i).getBytes(StandardCharsets.ISO_8859_1);

            offsets.add(out.size());
            writeAscii(out, pageObj + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 "
                + PAGE_WIDTH + " " + PAGE_HEIGHT + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> "
                + "/Contents " + contentObj + " 0 R >>\nendobj\n");

            offsets.add(out.size());
            writeAscii(out, contentObj + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
            out.write(streamBytes);
            writeAscii(out, "\nendstream\nendobj\n");
        }

        int xrefPos = out.size();
        writeAscii(out, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefPos + "\n%%EOF\n");

        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(out.toByteArray());
        }
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.ISO_8859_1));
    }
}
