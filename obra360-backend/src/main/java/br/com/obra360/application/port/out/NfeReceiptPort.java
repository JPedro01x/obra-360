package br.com.obra360.application.port.out;

import br.com.obra360.application.service.NfeReceiptService.CreateInvoice;
import br.com.obra360.application.service.NfeReceiptService.InvoiceDetail;
import br.com.obra360.application.service.NfeReceiptService.InvoicePage;
import br.com.obra360.application.service.NfeReceiptService.InvoiceSummary;

public interface NfeReceiptPort {
    InvoicePage list(Long tenant, int page, int size, String query);
    InvoiceDetail detail(Long tenant, Long id);
    InvoiceSummary create(Long tenant, CreateInvoice request, Long actor);
    InvoiceSummary registerStockEntry(Long tenant, Long id, Long actor);
    InvoiceSummary cancelPending(Long tenant, Long id, Long actor, String reason);
}
