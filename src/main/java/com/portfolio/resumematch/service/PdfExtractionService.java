package com.portfolio.resumematch.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class PdfExtractionService {

    public String extractText(MultipartFile file) {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IOException e) {
            throw new PdfExtractionException("Failed to extract text from PDF: " + e.getMessage(), e);
        }
    }

    public static class PdfExtractionException extends RuntimeException {
        public PdfExtractionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
