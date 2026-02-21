package com.aemcc.core.servlets;

import com.aemcc.core.models.ParsedContent;
import com.aemcc.core.services.ContentCreationException;
import com.aemcc.core.services.ContentCreatorService;
import com.aemcc.core.services.UrlContentException;
import com.aemcc.core.services.UrlContentService;
import com.google.gson.JsonObject;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Sling Servlet that handles URL-to-AEM content conversion requests.
 *
 * Accepts POST requests with a source URL and target path, fetches the URL content,
 * parses it into AEM-compatible components, and creates an AEM page.
 *
 * Endpoint: /bin/aemcc/convert (POST)
 * Parameters:
 *   - url:        The source URL to fetch content from (required)
 *   - parentPath: The JCR path where the page will be created (required)
 *   - pageName:   The name for the new page (required)
 */
@Component(
    service = Servlet.class,
    property = {
        "sling.servlet.paths=/bin/aemcc/convert",
        "sling.servlet.methods=POST"
    }
)
public class UrlContentConverterServlet extends SlingAllMethodsServlet {

    private static final Logger LOG = LoggerFactory.getLogger(UrlContentConverterServlet.class);
    private static final String CONTENT_TYPE_JSON = "application/json;charset=UTF-8";

    @Reference
    private UrlContentService urlContentService;

    @Reference
    private ContentCreatorService contentCreatorService;

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws IOException {

        response.setContentType(CONTENT_TYPE_JSON);

        String url = request.getParameter("url");
        String parentPath = request.getParameter("parentPath");
        String pageName = request.getParameter("pageName");

        // Validate inputs
        if (isBlank(url) || isBlank(parentPath) || isBlank(pageName)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Missing required parameters: url, parentPath, pageName");
            return;
        }

        // Basic URL validation
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "URL must start with http:// or https://");
            return;
        }

        // Validate parent path
        if (!parentPath.startsWith("/content/")) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "parentPath must be under /content/");
            return;
        }

        ResourceResolver resolver = request.getResourceResolver();

        try {
            // Step 1: Fetch and parse URL content
            LOG.info("Converting URL: {} to AEM content at {}/{}", url, parentPath, pageName);
            ParsedContent parsedContent = urlContentService.fetchAndParse(url);

            // Step 2: Create AEM page with content
            String pagePath = contentCreatorService.createPage(resolver, parentPath, pageName, parsedContent);

            // Step 3: Return success response
            JsonObject result = new JsonObject();
            result.addProperty("success", true);
            result.addProperty("pagePath", pagePath);
            result.addProperty("title", parsedContent.getTitle());
            result.addProperty("componentCount", parsedContent.getContentBlocks().size());
            result.addProperty("message", "Page created successfully from URL: " + url);

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(result.toString());

        } catch (UrlContentException e) {
            LOG.error("Failed to fetch/parse URL: {}", url, e);
            sendError(response, HttpServletResponse.SC_BAD_GATEWAY,
                    "Failed to fetch content from URL: " + e.getMessage());
        } catch (ContentCreationException e) {
            LOG.error("Failed to create AEM content for URL: {}", url, e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Failed to create AEM page: " + e.getMessage());
        }
    }

    private void sendError(SlingHttpServletResponse response, int statusCode, String message)
            throws IOException {
        JsonObject error = new JsonObject();
        error.addProperty("success", false);
        error.addProperty("error", message);
        response.setStatus(statusCode);
        response.getWriter().write(error.toString());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
