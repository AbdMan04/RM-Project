package com.rms.service;

import java.io.InputStream;

/** An uploaded file as received from the browser (independent of the Servlet API). */
public record ImageUpload(String fileName, String contentType, long size, InputStream content) {

    public boolean isPresent() {
        return fileName != null && !fileName.isBlank() && size > 0;
    }
}
