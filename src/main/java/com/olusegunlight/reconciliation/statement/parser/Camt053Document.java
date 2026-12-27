package com.olusegunlight.reconciliation.statement.parser;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import tools.jackson.dataformat.xml.annotation.JacksonXmlText;

import java.util.List;

record Camt053Document(@JsonProperty("BkToCstmrStmt") BankToCustomerStatement bankToCustomerStatement) {

    record BankToCustomerStatement(
            @JsonProperty("Stmt") @JacksonXmlElementWrapper(useWrapping = false) List<Statement> statements) {
    }

    record Statement(@JsonProperty("Ntry") @JacksonXmlElementWrapper(useWrapping = false) List<Entry> entries) {
    }

    record Entry(@JsonProperty("NtryRef") String entryReference,
                 @JsonProperty("Amt") Amount amount,
                 @JsonProperty("CdtDbtInd") String creditDebit,
                 @JsonProperty("Sts") Status status,
                 @JsonProperty("BookgDt") DateElement bookingDate,
                 @JsonProperty("ValDt") DateElement valueDate,
                 @JsonProperty("NtryDtls") EntryDetails details,
                 @JsonProperty("AddtlNtryInf") String additionalInformation) {
    }

    static final class Amount {
        @JacksonXmlProperty(isAttribute = true, localName = "Ccy")
        String currency;

        @JacksonXmlText
        String value;

        String currency() {
            return currency;
        }

        String value() {
            return value;
        }
    }

    record Status(@JsonProperty("Cd") String code) {
    }

    record DateElement(@JsonProperty("Dt") String date) {
    }

    record EntryDetails(@JsonProperty("TxDtls") @JacksonXmlElementWrapper(useWrapping = false)
                        List<TransactionDetails> transactions) {
    }

    record TransactionDetails(@JsonProperty("Refs") References references,
                              @JsonProperty("RmtInf") RemittanceInformation remittance) {
    }

    record References(@JsonProperty("EndToEndId") String endToEndId) {
    }

    record RemittanceInformation(@JsonProperty("Ustrd") String unstructured) {
    }
}
