package com.aemcc.core.models;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single content block extracted from a web page.
 * Each block maps to an AEM Core Component resource type.
 */
public class ContentBlock {

    /**
     * The type of content block, which maps to a specific AEM Core Component.
     */
    public enum BlockType {
        /** Maps to core/wcm/components/title/v3/title */
        TITLE,
        /** Maps to core/wcm/components/text/v2/text */
        TEXT,
        /** Maps to core/wcm/components/image/v3/image */
        IMAGE,
        /** Maps to core/wcm/components/list/v4/list */
        LIST,
        /** Maps to core/wcm/components/separator/v1/separator */
        SEPARATOR,
        /** Maps to core/wcm/components/teaser/v2/teaser */
        TEASER,
        /** Maps to core/wcm/components/embed/v1/embed */
        EMBED,
        /** Maps to core/wcm/components/button/v2/button */
        BUTTON
    }

    private BlockType type;
    private final Map<String, String> properties = new LinkedHashMap<>();

    public ContentBlock() {
    }

    public ContentBlock(BlockType type) {
        this.type = type;
    }

    public BlockType getType() {
        return type;
    }

    public void setType(BlockType type) {
        this.type = type;
    }

    public Map<String, String> getProperties() {
        return properties;
    }

    public void addProperty(String key, String value) {
        this.properties.put(key, value);
    }

    public String getProperty(String key) {
        return this.properties.get(key);
    }
}
