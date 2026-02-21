package com.aemcc.core.services;

import com.aemcc.core.models.ParsedContent;
import org.apache.sling.api.resource.ResourceResolver;

/**
 * Service interface for creating AEM pages from parsed URL content.
 * Takes structured content and creates AEM page nodes with Core Component
 * resource types under a specified parent path.
 */
public interface ContentCreatorService {

    /**
     * Creates an AEM page from the parsed content.
     *
     * @param resolver       the resource resolver for JCR operations
     * @param parentPath     the JCR path under which the new page is created
     * @param pageName       the name for the new page node
     * @param parsedContent  the structured content to convert into AEM components
     * @return the path of the created page
     * @throws ContentCreationException if page creation fails
     */
    String createPage(ResourceResolver resolver, String parentPath, String pageName,
                      ParsedContent parsedContent) throws ContentCreationException;
}
