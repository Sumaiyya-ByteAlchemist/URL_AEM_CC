package com.aemcc.core.services.impl;

import com.aemcc.core.models.ContentBlock;
import com.aemcc.core.models.ContentBlock.BlockType;
import com.aemcc.core.models.ParsedContent;
import com.aemcc.core.services.ContentCreationException;
import com.aemcc.core.services.ContentCreatorService;
import com.day.cq.wcm.api.Page;
import com.day.cq.wcm.api.PageManager;
import com.day.cq.wcm.api.WCMException;
import org.apache.sling.api.resource.ModifiableValueMap;
import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceUtil;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jcr.Node;
import javax.jcr.RepositoryException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OSGi service that creates AEM pages from parsed URL content.
 * Maps content blocks to AEM Core Component resource types and builds
 * the JCR node structure under a responsive grid layout container.
 */
@Component(service = ContentCreatorService.class, immediate = true)
public class ContentCreatorServiceImpl implements ContentCreatorService {

    private static final Logger LOG = LoggerFactory.getLogger(ContentCreatorServiceImpl.class);

    private static final String TEMPLATE_PATH = "/conf/url-content-converter/settings/wcm/templates/content-page";
    private static final String CONTAINER_PATH = "root/container";

    // AEM Core Component resource types (latest versions)
    private static final String RT_TITLE = "core/wcm/components/title/v3/title";
    private static final String RT_TEXT = "core/wcm/components/text/v2/text";
    private static final String RT_IMAGE = "core/wcm/components/image/v3/image";
    private static final String RT_LIST = "core/wcm/components/text/v2/text";
    private static final String RT_SEPARATOR = "core/wcm/components/separator/v1/separator";
    private static final String RT_TEASER = "core/wcm/components/teaser/v2/teaser";
    private static final String RT_EMBED = "core/wcm/components/embed/v1/embed";
    private static final String RT_BUTTON = "core/wcm/components/button/v2/button";
    private static final String RT_CONTAINER = "core/wcm/components/container/v1/container";

    @Override
    public String createPage(ResourceResolver resolver, String parentPath, String pageName,
                             ParsedContent parsedContent) throws ContentCreationException {
        if (resolver == null || parentPath == null || pageName == null || parsedContent == null) {
            throw new ContentCreationException("All parameters are required and must not be null");
        }

        LOG.info("Creating AEM page: {}/{}", parentPath, pageName);

        try {
            PageManager pageManager = resolver.adaptTo(PageManager.class);
            if (pageManager == null) {
                throw new ContentCreationException("Unable to obtain PageManager");
            }

            // Sanitize the page name
            String sanitizedName = sanitizePageName(pageName);

            // Create the page using the editable template
            String pageTitle = parsedContent.getTitle() != null ? parsedContent.getTitle() : sanitizedName;
            Page newPage = pageManager.create(parentPath, sanitizedName, TEMPLATE_PATH, pageTitle);

            if (newPage == null) {
                throw new ContentCreationException("Failed to create page at " + parentPath + "/" + sanitizedName);
            }

            String pagePath = newPage.getPath();
            LOG.info("Page created at: {}", pagePath);

            // Set page properties
            setPageProperties(newPage, parsedContent);

            // Create the layout container and populate with components
            String containerNodePath = pagePath + "/jcr:content/" + CONTAINER_PATH;
            Resource containerResource = ResourceUtil.getOrCreateResource(resolver,
                    containerNodePath, "nt:unstructured", "nt:unstructured", false);

            if (containerResource != null) {
                ModifiableValueMap containerProps = containerResource.adaptTo(ModifiableValueMap.class);
                if (containerProps != null) {
                    containerProps.put("sling:resourceType", RT_CONTAINER);
                }
            }

            // Add content blocks as child components
            addContentBlocks(resolver, containerNodePath, parsedContent.getContentBlocks());

            // Save changes
            resolver.commit();
            LOG.info("Successfully created page with {} components at: {}",
                    parsedContent.getContentBlocks().size(), pagePath);

            return pagePath;

        } catch (WCMException e) {
            throw new ContentCreationException("WCM error creating page: " + e.getMessage(), e);
        } catch (PersistenceException e) {
            throw new ContentCreationException("Persistence error creating page: " + e.getMessage(), e);
        }
    }

    private void setPageProperties(Page page, ParsedContent parsedContent) {
        Resource contentResource = page.getContentResource();
        if (contentResource == null) {
            return;
        }
        ModifiableValueMap props = contentResource.adaptTo(ModifiableValueMap.class);
        if (props == null) {
            return;
        }

        if (parsedContent.getDescription() != null) {
            props.put("jcr:description", parsedContent.getDescription());
        }
        if (parsedContent.getSourceUrl() != null) {
            props.put("sourceUrl", parsedContent.getSourceUrl());
        }
    }

    private void addContentBlocks(ResourceResolver resolver, String containerPath,
                                  List<ContentBlock> blocks) throws PersistenceException {
        int index = 0;
        for (ContentBlock block : blocks) {
            String nodeName = getNodeName(block.getType(), index);
            String nodePath = containerPath + "/" + nodeName;

            Map<String, Object> properties = new HashMap<>();
            properties.put("jcr:primaryType", "nt:unstructured");
            properties.put("sling:resourceType", getResourceType(block.getType()));

            // Add block-specific properties
            for (Map.Entry<String, String> entry : block.getProperties().entrySet()) {
                properties.put(entry.getKey(), entry.getValue());
            }

            ResourceUtil.getOrCreateResource(resolver, nodePath, properties, "nt:unstructured", false);
            index++;
        }
    }

    private String getResourceType(BlockType type) {
        switch (type) {
            case TITLE:
                return RT_TITLE;
            case TEXT:
                return RT_TEXT;
            case IMAGE:
                return RT_IMAGE;
            case LIST:
                return RT_LIST;
            case SEPARATOR:
                return RT_SEPARATOR;
            case TEASER:
                return RT_TEASER;
            case EMBED:
                return RT_EMBED;
            case BUTTON:
                return RT_BUTTON;
            default:
                return RT_TEXT;
        }
    }

    private String getNodeName(BlockType type, int index) {
        String prefix;
        switch (type) {
            case TITLE:
                prefix = "title";
                break;
            case TEXT:
                prefix = "text";
                break;
            case IMAGE:
                prefix = "image";
                break;
            case LIST:
                prefix = "list";
                break;
            case SEPARATOR:
                prefix = "separator";
                break;
            case TEASER:
                prefix = "teaser";
                break;
            case EMBED:
                prefix = "embed";
                break;
            case BUTTON:
                prefix = "button";
                break;
            default:
                prefix = "component";
                break;
        }
        return prefix + "_" + index;
    }

    private String sanitizePageName(String name) {
        return name.toLowerCase()
                .replaceAll("[^a-z0-9-]", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");
    }
}
