package com.turkerozturk.pdf;

import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Closed set: never use a request value as a file path, template or converter command. */
public enum OfficeFormat {
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    ODT("application/vnd.oasis.opendocument.text");
    private final String mediaType;
    OfficeFormat(String mediaType) { this.mediaType = mediaType; }
    public String mediaType() { return mediaType; }
    public String extension() { return name().toLowerCase(Locale.ROOT); }
    public String filename(String title, long id) {
        String pdf = PdfFilename.create(title, id);
        return pdf.substring(0, pdf.length() - 4) + "." + extension();
    }
    public static OfficeFormat parse(String value) {
        if (value != null) for (var format : values())
            if (format.extension().equals(value)) return format;
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
