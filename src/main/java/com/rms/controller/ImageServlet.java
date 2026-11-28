package com.rms.controller;

import com.rms.service.ImageStorageService;
import com.rms.web.AppContextListener;
import com.rms.web.BaseServlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Serves uploaded resource images from the upload folder (signed-in users only). */
@WebServlet("/images/*")
public class ImageServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ImageStorageService images = (ImageStorageService) getServletContext().getAttribute(AppContextListener.IMAGE_STORAGE);
        String name = action(req);
        Optional<Path> file = images.resolve(name);
        if (file.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        resp.setContentType(ImageStorageService.contentTypeOf(name));
        resp.setContentLengthLong(Files.size(file.get()));
        resp.setHeader("Cache-Control", "private, max-age=86400");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        Files.copy(file.get(), resp.getOutputStream());
    }
}
