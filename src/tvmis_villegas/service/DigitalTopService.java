package tvmis_villegas.service;

import java.io.File;
import java.io.IOException;
import java.util.List;
import tvmis_villegas.dao.ViolationSummary;
import tvmis_villegas.model.DigitalTop;

/**
 * Service abstraction for generating, persisting, and exporting Digital T.O.P. documents.
 */
public interface DigitalTopService {
    DigitalTop findByApprehensionId(int apprehensionId);
    DigitalTop findByTopNumber(String topNumber);
    List<DigitalTop> findAll();
    String previewNextTopNumber();
    DigitalTop generateAndSave(int apprehensionId);
    boolean verifyExternalSettlement(int apprehensionId, String officialReceiptNo);
    boolean deleteTopRecord(int topPermitId);
    void exportTopPdf(int apprehensionId, File destination) throws IOException;
    ViolationSummary loadApprehensionDetails(int apprehensionId);
}
