package com.aemcc.core.services;

import com.aemcc.core.models.ParsedContent;

/**
 * Service interface for fetching and parsing content from a URL.
 * Retrieves the HTML from a given URL and produces a structured ParsedContent model
 * that maps to AEM Core Component resource types.
 */
public interface UrlContentService {

    /**
     * Fetches HTML from the given URL and parses it into a structured content model.
     *
     * @param url the URL to fetch content from
     * @return ParsedContent containing structured content blocks mapped to AEM components
     * @throws UrlContentException if the URL cannot be fetched or parsed
     */
    ParsedContent fetchAndParse(String url) throws UrlContentException;
}
