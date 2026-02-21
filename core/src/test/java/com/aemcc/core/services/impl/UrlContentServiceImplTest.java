package com.aemcc.core.services.impl;

import com.aemcc.core.models.ContentBlock;
import com.aemcc.core.models.ParsedContent;
import com.aemcc.core.services.UrlContentException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UrlContentServiceImplTest {

    private UrlContentServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UrlContentServiceImpl();
    }

    @Test
    void testParseDocument_withTitle() {
        String html = "<html><head><title>Test Page</title></head>"
                + "<body><h1>Hello World</h1><p>Some content here.</p></body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        assertEquals("Test Page", result.getTitle());
        assertEquals("https://example.com", result.getSourceUrl());
        assertFalse(result.getContentBlocks().isEmpty());
    }

    @Test
    void testParseDocument_withMetaDescription() {
        String html = "<html><head>"
                + "<meta name=\"description\" content=\"A test description\">"
                + "</head><body><p>Content</p></body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        assertEquals("A test description", result.getDescription());
    }

    @Test
    void testParseDocument_headings() {
        String html = "<html><body>"
                + "<h1>Title 1</h1>"
                + "<h2>Title 2</h2>"
                + "<h3>Title 3</h3>"
                + "</body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        long titleCount = result.getContentBlocks().stream()
                .filter(b -> b.getType() == ContentBlock.BlockType.TITLE)
                .count();
        assertEquals(3, titleCount);
    }

    @Test
    void testParseDocument_paragraphs() {
        String html = "<html><body>"
                + "<p>First paragraph</p>"
                + "<p>Second paragraph</p>"
                + "</body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        long textCount = result.getContentBlocks().stream()
                .filter(b -> b.getType() == ContentBlock.BlockType.TEXT)
                .count();
        assertEquals(2, textCount);
    }

    @Test
    void testParseDocument_images() {
        String html = "<html><body>"
                + "<img src=\"https://example.com/img.jpg\" alt=\"Test Image\">"
                + "</body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        long imageCount = result.getContentBlocks().stream()
                .filter(b -> b.getType() == ContentBlock.BlockType.IMAGE)
                .count();
        assertEquals(1, imageCount);
        ContentBlock imageBlock = result.getContentBlocks().stream()
                .filter(b -> b.getType() == ContentBlock.BlockType.IMAGE)
                .findFirst().orElseThrow();
        assertEquals("Test Image", imageBlock.getProperty("alt"));
    }

    @Test
    void testParseDocument_lists() {
        String html = "<html><body>"
                + "<ul><li>Item 1</li><li>Item 2</li></ul>"
                + "</body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        long listCount = result.getContentBlocks().stream()
                .filter(b -> b.getType() == ContentBlock.BlockType.LIST)
                .count();
        assertEquals(1, listCount);
    }

    @Test
    void testParseDocument_separator() {
        String html = "<html><body><hr></body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        long separatorCount = result.getContentBlocks().stream()
                .filter(b -> b.getType() == ContentBlock.BlockType.SEPARATOR)
                .count();
        assertEquals(1, separatorCount);
    }

    @Test
    void testParseDocument_prefersMainContent() {
        String html = "<html><body>"
                + "<nav><a href='/'>Home</a></nav>"
                + "<main><h1>Main Content</h1><p>Main paragraph</p></main>"
                + "<footer><p>Footer text</p></footer>"
                + "</body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        // Should only parse content from <main>, not nav or footer
        assertTrue(result.getContentBlocks().size() <= 2);
    }

    @Test
    void testParseDocument_skipsScriptsAndStyles() {
        String html = "<html><body>"
                + "<script>var x = 1;</script>"
                + "<style>.test { color: red; }</style>"
                + "<p>Visible content</p>"
                + "</body></html>";
        Document doc = Jsoup.parse(html);

        ParsedContent result = service.parseDocument(doc, "https://example.com");

        assertEquals(1, result.getContentBlocks().size());
        assertEquals(ContentBlock.BlockType.TEXT, result.getContentBlocks().get(0).getType());
    }

    @Test
    void testFetchAndParse_nullUrl() {
        assertThrows(UrlContentException.class, () -> service.fetchAndParse(null));
    }

    @Test
    void testFetchAndParse_emptyUrl() {
        assertThrows(UrlContentException.class, () -> service.fetchAndParse(""));
    }

    @Test
    void testFetchAndParse_blankUrl() {
        assertThrows(UrlContentException.class, () -> service.fetchAndParse("   "));
    }
}
