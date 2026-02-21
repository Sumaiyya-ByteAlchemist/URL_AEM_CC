package com.aemcc.core.models;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents parsed web page content, structured as a list of content blocks
 * that map to AEM Core Components.
 */
public class ParsedContent {

    private String title;
    private String description;
    private String sourceUrl;
    private final List<ContentBlock> contentBlocks = new ArrayList<>();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public void setSourceUrl(String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public List<ContentBlock> getContentBlocks() {
        return contentBlocks;
    }

    public void addContentBlock(ContentBlock block) {
        this.contentBlocks.add(block);
    }
}
