package com.aemcc.core.services.impl;

import com.aemcc.core.models.ContentBlock;
import com.aemcc.core.models.ContentBlock.BlockType;
import com.aemcc.core.models.ParsedContent;
import com.aemcc.core.services.UrlContentException;
import com.aemcc.core.services.UrlContentService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * OSGi service that fetches HTML from a URL and parses it into structured
 * content blocks mapped to AEM Core Components.
 *
 * Uses Jsoup for HTTP fetching and DOM parsing. The service extracts headings,
 * paragraphs, images, lists, links, and embedded content, mapping each to the
 * corresponding AEM Core Component resource type.
 */
@Component(service = UrlContentService.class, immediate = true)
@Designate(ocd = UrlContentServiceImpl.Config.class)
public class UrlContentServiceImpl implements UrlContentService {

    private static final Logger LOG = LoggerFactory.getLogger(UrlContentServiceImpl.class);

    private static final int DEFAULT_TIMEOUT = 10000;
    private static final int MAX_BODY_SIZE = 5 * 1024 * 1024; // 5 MB

    @ObjectClassDefinition(
        name = "URL Content Service Configuration",
        description = "Configuration for the URL content fetching service"
    )
    @interface Config {
        @AttributeDefinition(name = "Connection Timeout (ms)", description = "Timeout for HTTP connections in milliseconds")
        int connectionTimeout() default DEFAULT_TIMEOUT;

        @AttributeDefinition(name = "User Agent", description = "User-Agent header sent with HTTP requests")
        String userAgent() default "Mozilla/5.0 (compatible; AEM-Content-Converter/1.0)";

        @AttributeDefinition(name = "Max Body Size (bytes)", description = "Maximum response body size in bytes")
        int maxBodySize() default MAX_BODY_SIZE;

        @AttributeDefinition(name = "Follow Redirects", description = "Whether to follow HTTP redirects")
        boolean followRedirects() default true;
    }

    private int connectionTimeout;
    private String userAgent;
    private int maxBodySize;
    private boolean followRedirects;

    @Activate
    protected void activate(Config config) {
        this.connectionTimeout = config.connectionTimeout();
        this.userAgent = config.userAgent();
        this.maxBodySize = config.maxBodySize();
        this.followRedirects = config.followRedirects();
        LOG.info("UrlContentService activated with timeout={}ms, userAgent={}", connectionTimeout, userAgent);
    }

    @Override
    public ParsedContent fetchAndParse(String url) throws UrlContentException {
        if (url == null || url.isBlank()) {
            throw new UrlContentException("URL must not be null or empty");
        }

        LOG.info("Fetching content from URL: {}", url);

        try {
            Document doc = Jsoup.connect(url)
                    .timeout(connectionTimeout)
                    .userAgent(userAgent)
                    .maxBodySize(maxBodySize)
                    .followRedirects(followRedirects)
                    .get();

            return parseDocument(doc, url);
        } catch (IOException e) {
            throw new UrlContentException("Failed to fetch URL: " + url, e);
        }
    }

    /**
     * Parses an HTML Document into structured content blocks.
     */
    ParsedContent parseDocument(Document doc, String sourceUrl) {
        ParsedContent content = new ParsedContent();
        content.setSourceUrl(sourceUrl);

        // Extract page title
        String title = doc.title();
        if (title != null && !title.isBlank()) {
            content.setTitle(title);
        }

        // Extract meta description
        Element metaDesc = doc.selectFirst("meta[name=description]");
        if (metaDesc != null) {
            content.setDescription(metaDesc.attr("content"));
        }

        // Parse the main content area (prefer <main>, <article>, or fall back to <body>)
        Element contentRoot = doc.selectFirst("main");
        if (contentRoot == null) {
            contentRoot = doc.selectFirst("article");
        }
        if (contentRoot == null) {
            contentRoot = doc.body();
        }

        if (contentRoot == null) {
            return content;
        }

        // Process child elements
        parseElements(contentRoot, content);

        LOG.info("Parsed {} content blocks from URL: {}", content.getContentBlocks().size(), sourceUrl);
        return content;
    }

    /**
     * Recursively parses DOM elements into content blocks.
     */
    private void parseElements(Element root, ParsedContent content) {
        for (Element child : root.children()) {
            String tagName = child.tagName().toLowerCase();

            switch (tagName) {
                case "h1":
                case "h2":
                case "h3":
                case "h4":
                case "h5":
                case "h6":
                    parseHeading(child, content);
                    break;
                case "p":
                    parseParagraph(child, content);
                    break;
                case "img":
                    parseImage(child, content);
                    break;
                case "ul":
                case "ol":
                    parseList(child, content);
                    break;
                case "hr":
                    parseSeparator(content);
                    break;
                case "a":
                    parseLink(child, content);
                    break;
                case "iframe":
                case "video":
                case "audio":
                    parseEmbed(child, content);
                    break;
                case "figure":
                    parseFigure(child, content);
                    break;
                case "blockquote":
                    parseBlockquote(child, content);
                    break;
                case "header":
                case "footer":
                case "nav":
                    // Skip navigation and structural elements
                    break;
                case "script":
                case "style":
                case "noscript":
                    // Skip non-content elements
                    break;
                case "div":
                case "section":
                case "article":
                case "aside":
                case "main":
                    // Recurse into container elements
                    parseElements(child, content);
                    break;
                default:
                    // For other elements with text content, treat as text
                    if (child.hasText() && !child.text().isBlank()) {
                        parseGenericText(child, content);
                    }
                    break;
            }
        }
    }

    private void parseHeading(Element element, ParsedContent content) {
        String text = element.text().trim();
        if (text.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.TITLE);
        block.addProperty("jcr:title", text);
        block.addProperty("type", element.tagName().toLowerCase());
        content.addContentBlock(block);
    }

    private void parseParagraph(Element element, ParsedContent content) {
        // Check if paragraph contains only an image
        Element img = element.selectFirst("img");
        if (img != null && element.text().isBlank()) {
            parseImage(img, content);
            return;
        }

        String html = element.html().trim();
        if (html.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.TEXT);
        block.addProperty("text", html);
        block.addProperty("textIsRich", "true");
        content.addContentBlock(block);
    }

    private void parseImage(Element element, ParsedContent content) {
        String src = element.absUrl("src");
        if (src.isEmpty()) {
            src = element.attr("src");
        }
        if (src.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.IMAGE);
        block.addProperty("fileReference", src);
        String alt = element.attr("alt");
        if (!alt.isEmpty()) {
            block.addProperty("alt", alt);
        }
        String title = element.attr("title");
        if (!title.isEmpty()) {
            block.addProperty("jcr:title", title);
        }
        content.addContentBlock(block);
    }

    private void parseList(Element element, ParsedContent content) {
        Elements items = element.select("> li");
        if (items.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.LIST);
        StringBuilder listHtml = new StringBuilder();
        String listTag = element.tagName().toLowerCase();
        listHtml.append("<").append(listTag).append(">");
        for (Element li : items) {
            listHtml.append("<li>").append(li.html()).append("</li>");
        }
        listHtml.append("</").append(listTag).append(">");
        block.addProperty("text", listHtml.toString());
        block.addProperty("textIsRich", "true");
        content.addContentBlock(block);
    }

    private void parseSeparator(ParsedContent content) {
        content.addContentBlock(new ContentBlock(BlockType.SEPARATOR));
    }

    private void parseLink(Element element, ParsedContent content) {
        String href = element.absUrl("href");
        if (href.isEmpty()) {
            href = element.attr("href");
        }
        String text = element.text().trim();
        if (text.isEmpty() || href.isEmpty()) {
            return;
        }

        // If the link looks like a button (has a class with "btn" or "button"), treat as button
        String classes = element.className().toLowerCase();
        if (classes.contains("btn") || classes.contains("button") || classes.contains("cta")) {
            ContentBlock block = new ContentBlock(BlockType.BUTTON);
            block.addProperty("jcr:title", text);
            block.addProperty("link", href);
            content.addContentBlock(block);
        } else {
            // Otherwise embed link in a text block
            ContentBlock block = new ContentBlock(BlockType.TEXT);
            block.addProperty("text", "<p><a href=\"" + href + "\">" + text + "</a></p>");
            block.addProperty("textIsRich", "true");
            content.addContentBlock(block);
        }
    }

    private void parseEmbed(Element element, ParsedContent content) {
        String src = element.absUrl("src");
        if (src.isEmpty()) {
            src = element.attr("src");
        }
        if (src.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.EMBED);
        block.addProperty("url", src);
        content.addContentBlock(block);
    }

    private void parseFigure(Element element, ParsedContent content) {
        Element img = element.selectFirst("img");
        if (img != null) {
            parseImage(img, content);
        }
        Element caption = element.selectFirst("figcaption");
        if (caption != null && !caption.text().isBlank()) {
            ContentBlock block = new ContentBlock(BlockType.TEXT);
            block.addProperty("text", "<p><em>" + caption.text() + "</em></p>");
            block.addProperty("textIsRich", "true");
            content.addContentBlock(block);
        }
    }

    private void parseBlockquote(Element element, ParsedContent content) {
        String text = element.html().trim();
        if (text.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.TEXT);
        block.addProperty("text", "<blockquote>" + text + "</blockquote>");
        block.addProperty("textIsRich", "true");
        content.addContentBlock(block);
    }

    private void parseGenericText(Element element, ParsedContent content) {
        String text = element.text().trim();
        if (text.isEmpty()) {
            return;
        }
        ContentBlock block = new ContentBlock(BlockType.TEXT);
        block.addProperty("text", "<p>" + text + "</p>");
        block.addProperty("textIsRich", "true");
        content.addContentBlock(block);
    }
}
