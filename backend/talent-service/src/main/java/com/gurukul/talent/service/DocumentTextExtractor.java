package com.gurukul.talent.service;

import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

/**
 * Best-effort text extraction over an uploaded document, run synchronously
 * inline during the upload request itself — small resume-sized files, so the
 * added latency is acceptable, and it keeps this feature self-contained
 * without a separate async worker. A failure here must never fail the whole
 * upload: the file is still stored and usable even if extraction fails, so
 * this returns {@code null} on failure rather than throwing.
 */
@Service
public class DocumentTextExtractor {

    private static final Logger log = LoggerFactory.getLogger(DocumentTextExtractor.class);

    public String extractText(InputStream content) {
        try {
            return new Tika().parseToString(content);
        } catch (IOException | TikaException e) {
            log.warn("Text extraction failed for uploaded document", e);
            return null;
        }
    }
}
