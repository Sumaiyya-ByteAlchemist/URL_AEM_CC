package com.aemcc.core.servlets;

import com.aemcc.core.models.ParsedContent;
import com.aemcc.core.services.ContentCreatorService;
import com.aemcc.core.services.UrlContentService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.ResourceResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UrlContentConverterServletTest {

    @Mock
    private UrlContentService urlContentService;

    @Mock
    private ContentCreatorService contentCreatorService;

    @Mock
    private SlingHttpServletRequest request;

    @Mock
    private SlingHttpServletResponse response;

    @Mock
    private ResourceResolver resourceResolver;

    @InjectMocks
    private UrlContentConverterServlet servlet;

    private StringWriter responseWriter;

    @BeforeEach
    void setUp() throws Exception {
        responseWriter = new StringWriter();
        lenient().when(response.getWriter()).thenReturn(new PrintWriter(responseWriter));
    }

    @Test
    void testDoPost_missingUrl() throws Exception {
        when(request.getParameter("url")).thenReturn(null);
        when(request.getParameter("parentPath")).thenReturn("/content/test");
        when(request.getParameter("pageName")).thenReturn("test-page");

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(responseWriter.toString().contains("Missing required parameters"));
    }

    @Test
    void testDoPost_invalidUrl() throws Exception {
        when(request.getParameter("url")).thenReturn("not-a-url");
        when(request.getParameter("parentPath")).thenReturn("/content/test");
        when(request.getParameter("pageName")).thenReturn("test-page");

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(responseWriter.toString().contains("URL must start with"));
    }

    @Test
    void testDoPost_invalidParentPath() throws Exception {
        when(request.getParameter("url")).thenReturn("https://example.com");
        when(request.getParameter("parentPath")).thenReturn("/apps/test");
        when(request.getParameter("pageName")).thenReturn("test-page");

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertTrue(responseWriter.toString().contains("parentPath must be under /content/"));
    }

    @Test
    void testDoPost_successfulConversion() throws Exception {
        when(request.getParameter("url")).thenReturn("https://example.com");
        when(request.getParameter("parentPath")).thenReturn("/content/url-content-converter");
        when(request.getParameter("pageName")).thenReturn("test-page");
        when(request.getResourceResolver()).thenReturn(resourceResolver);

        ParsedContent parsedContent = new ParsedContent();
        parsedContent.setTitle("Example Page");
        when(urlContentService.fetchAndParse("https://example.com")).thenReturn(parsedContent);
        when(contentCreatorService.createPage(any(), anyString(), anyString(), any()))
                .thenReturn("/content/url-content-converter/test-page");

        servlet.doPost(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        String output = responseWriter.toString();
        assertTrue(output.contains("\"success\":true"));
        assertTrue(output.contains("test-page"));
    }
}
