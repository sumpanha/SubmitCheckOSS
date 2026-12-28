package com.submitcheck.documents;

import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.config.SubmitCheckProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class FileValidationService {

    private final long maxDocumentSizeBytes;
    private final long maxVideoSizeBytes;

    public FileValidationService(SubmitCheckProperties properties) {
        this.maxDocumentSizeBytes = properties.uploads() != null && properties.uploads().maxDocumentSizeBytes() > 0
                ? properties.uploads().maxDocumentSizeBytes()
                : 26_214_400L;
        this.maxVideoSizeBytes = properties.uploads() != null && properties.uploads().maxVideoSizeBytes() > 0
                ? properties.uploads().maxVideoSizeBytes()
                : 104_857_600L;
    }

    public record ValidatedFile(
            String sanitizedFilename,
            FileFormat format,
            String canonicalContentType,
            byte[] bytes,
            String sha256Checksum
    ) {}

    public ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("EMPTY_FILE", "Please upload a non-empty file.");
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        FileFormat format = detectFormatByExtension(originalName);

        long maxAllowed = (format == FileFormat.MP4) ? maxVideoSizeBytes : maxDocumentSizeBytes;
        if (file.getSize() > maxAllowed) {
            throw new BadRequestException(
                    "FILE_TOO_LARGE",
                    String.format("File exceeds maximum allowed size (%d MB for %s).", maxAllowed / (1024 * 1024), format)
            );
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("UNREADABLE_FILE", "Could not read uploaded file contents.");
        }

        if (bytes.length == 0) {
            throw new BadRequestException("EMPTY_FILE", "Uploaded file is empty.");
        }

        verifyMagicBytesAndStructure(format, bytes);

        return new ValidatedFile(
                originalName,
                format,
                canonicalMimeType(format),
                bytes,
                sha256Hex(bytes)
        );
    }

    public String sanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new BadRequestException("INVALID_FILENAME", "Uploaded file must have a filename.");
        }
        String base = rawFilename.replace("\\", "/");
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash >= 0) {
            base = base.substring(lastSlash + 1);
        }
        String cleaned = base.replaceAll("[^a-zA-Z0-9._\\- ()]", "_").trim();
        if (cleaned.isEmpty() || cleaned.startsWith(".")) {
            throw new BadRequestException("INVALID_FILENAME", "Uploaded filename is not valid.");
        }
        if (cleaned.length() > 240) {
            int dot = cleaned.lastIndexOf('.');
            String ext = dot > 0 ? cleaned.substring(dot) : "";
            cleaned = cleaned.substring(0, Math.min(200, cleaned.length())) + ext;
        }
        return cleaned;
    }

    private FileFormat detectFormatByExtension(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) return FileFormat.PDF;
        if (lower.endsWith(".docx")) return FileFormat.DOCX;
        if (lower.endsWith(".pptx")) return FileFormat.PPTX;
        if (lower.endsWith(".txt")) return FileFormat.TXT;
        if (lower.endsWith(".mp4")) return FileFormat.MP4;
        throw new BadRequestException(
                "UNSUPPORTED_FILE_FORMAT",
                "Unsupported file format. Accepted formats are PDF, DOCX, PPTX, TXT, and MP4."
        );
    }

    private void verifyMagicBytesAndStructure(FileFormat format, byte[] bytes) {
        switch (format) {
            case PDF -> {
                if (bytes.length < 5
                        || bytes[0] != 0x25 || bytes[1] != 0x50 || bytes[2] != 0x44
                        || bytes[3] != 0x46 || bytes[4] != 0x2D) {
                    throw new BadRequestException("INVALID_FILE_SIGNATURE",
                            "File extension is .pdf, but file contents do not have a valid PDF header.");
                }
            }
            case DOCX -> {
                verifyZipHeader(bytes, "DOCX");
                verifyZipContainsEntry(bytes, "word/document.xml",
                        "File extension is .docx, but archive does not contain a valid Word document structure.");
            }
            case PPTX -> {
                verifyZipHeader(bytes, "PPTX");
                verifyZipContainsEntry(bytes, "ppt/presentation.xml",
                        "File extension is .pptx, but archive does not contain a valid PowerPoint structure.");
            }
            case TXT -> {
                for (int i = 0; i < Math.min(bytes.length, 4096); i++) {
                    if (bytes[i] == 0x00) {
                        throw new BadRequestException("INVALID_FILE_SIGNATURE",
                                "File extension is .txt, but binary null bytes were detected.");
                    }
                }
                try {
                    StandardCharsets.UTF_8.newDecoder()
                            .onMalformedInput(CodingErrorAction.REPORT)
                            .onUnmappableCharacter(CodingErrorAction.REPORT)
                            .decode(ByteBuffer.wrap(bytes));
                } catch (CharacterCodingException ex) {
                    throw new BadRequestException("INVALID_TEXT_ENCODING",
                            "Text file is not valid UTF-8 text.");
                }
            }
            case MP4 -> {
                if (bytes.length < 12
                        || bytes[4] != 'f' || bytes[5] != 't' || bytes[6] != 'y' || bytes[7] != 'p') {
                    throw new BadRequestException("INVALID_FILE_SIGNATURE",
                            "File extension is .mp4, but file does not have a valid MP4 ftyp box header.");
                }
            }
        }
    }

    private void verifyZipHeader(byte[] bytes, String label) {
        if (bytes.length < 4
                || bytes[0] != 0x50 || bytes[1] != 0x4B || bytes[2] != 0x03 || bytes[3] != 0x04) {
            throw new BadRequestException("INVALID_FILE_SIGNATURE",
                    "File extension is ." + label.toLowerCase(Locale.ROOT) + ", but file is not a valid OOXML ZIP package.");
        }
    }

    private void verifyZipContainsEntry(byte[] bytes, String requiredEntry, String errorMessage) {
        int entryCount = 0;
        boolean found = false;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entryCount++;
                if (entryCount > 2000) {
                    throw new BadRequestException("INVALID_ARCHIVE", "Archive contains too many entries.");
                }
                String name = entry.getName();
                if (name.contains("..")) {
                    throw new BadRequestException("INVALID_ARCHIVE", "Archive contains unsafe path traversal entries.");
                }
                if (requiredEntry.equals(name)) {
                    found = true;
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("CORRUPT_ARCHIVE", "Uploaded OOXML archive could not be opened.");
        }
        if (!found) {
            throw new BadRequestException("INVALID_FILE_SIGNATURE", errorMessage);
        }
    }

    private String canonicalMimeType(FileFormat format) {
        return switch (format) {
            case PDF -> "application/pdf";
            case DOCX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case PPTX -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            case TXT -> "text/plain";
            case MP4 -> "video/mp4";
        };
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
