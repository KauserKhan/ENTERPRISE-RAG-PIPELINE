package com.enterprise.rag.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Document Parser Service
 * Extracts text from various document formats
 */
@Service
@Slf4j
public class DocumentParserService {

    private final Tika tika = new Tika();

    /**
     * Parse document and extract text content
     */
    public DocumentContent parse(MultipartFile file) throws IOException {
        String fileName = file.getOriginalFilename();
        String contentType = file.getContentType();
        String extension = getExtension(fileName);
        
        String content;
        
        if (extension.equals("pdf")) {
            content = extractPdfText(file.getInputStream());
        } else if (extension.equals("docx")) {
            content = extractDocxText(file.getInputStream());
        } else if (extension.equals("txt") || extension.equals("md")) {
            content = extractTextFile(file.getInputStream());
        } else {
            // Try Tika for other formats
            content = tika.parseToString(file.getInputStream());
        }

        String checksum = calculateChecksum(content);
        int wordCount = countWords(content);

        return new DocumentContent(fileName, content, extension, file.getSize(), checksum, wordCount);
    }

    /**
     * Parse document from file path
     */
    public DocumentContent parse(Path filePath) throws IOException {
        String fileName = filePath.getFileName().toString();
        String extension = getExtension(fileName);
        
        String content;
        long fileSize = Files.size(filePath);

        if (extension.equals("pdf")) {
            content = extractPdfText(Files.newInputStream(filePath));
        } else if (extension.equals("docx")) {
            content = extractDocxText(Files.newInputStream(filePath));
        } else if (extension.equals("txt") || extension.equals("md")) {
            content = Files.readString(filePath);
        } else {
            content = tika.parseToString(Files.newInputStream(filePath));
        }

        String checksum = calculateChecksum(content);
        int wordCount = countWords(content);

        return new DocumentContent(fileName, content, extension, fileSize, checksum, wordCount);
    }

    /**
     * Extract text from PDF
     */
    private String extractPdfText(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            log.error("Failed to extract PDF text: {}", e.getMessage());
            throw new IOException("Failed to parse PDF: " + e.getMessage());
        }
    }

    /**
     * Extract text from DOCX
     */
    private String extractDocxText(InputStream inputStream) throws IOException {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder sb = new StringBuilder();
            
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                sb.append(paragraph.getText());
                sb.append("\n");
            }
            
            return sb.toString();
        } catch (Exception e) {
            log.error("Failed to extract DOCX text: {}", e.getMessage());
            throw new IOException("Failed to parse DOCX: " + e.getMessage());
        }
    }

    /**
     * Extract text from plain text file
     */
    private String extractTextFile(InputStream inputStream) throws IOException {
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }

    /**
     * Parse zip file and extract documents
     */
    public java.util.List<DocumentContent> parseZip(InputStream inputStream) throws IOException {
        java.util.List<DocumentContent> contents = new java.util.ArrayList<>();
        
        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && isSupportedFile(entry.getName())) {
                    try {
                        String content = new String(zis.readAllBytes(), StandardCharsets.UTF_8);
                        String checksum = calculateChecksum(content);
                        int wordCount = countWords(content);
                        
                        contents.add(new DocumentContent(
                                entry.getName(),
                                content,
                                getExtension(entry.getName()),
                                entry.getSize(),
                                checksum,
                                wordCount
                        ));
                    } catch (Exception e) {
                        log.warn("Failed to parse {} in zip: {}", entry.getName(), e.getMessage());
                    }
                }
            }
        }
        
        return contents;
    }

    private String getExtension(String fileName) {
        if (fileName == null) return "";
        int lastDot = fileName.lastIndexOf('.');
        return lastDot > 0 ? fileName.substring(lastDot + 1).toLowerCase() : "";
    }

    private boolean isSupportedFile(String fileName) {
        String ext = getExtension(fileName);
        return ext.equals("pdf") || ext.equals("docx") || ext.equals("txt") 
                || ext.equals("md") || ext.equals("html") || ext.equals("xml");
    }

    private String calculateChecksum(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return "";
        }
    }

    private int countWords(String text) {
        if (text == null || text.isEmpty()) return 0;
        return text.split("\\s+").length;
    }

    /**
     * Document content record
     */
    public record DocumentContent(
            String fileName,
            String content,
            String fileType,
            long fileSize,
            String checksum,
            int wordCount
    ) {}
}