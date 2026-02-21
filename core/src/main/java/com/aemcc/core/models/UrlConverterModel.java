package com.aemcc.core.models;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;

/**
 * Sling Model for the URL Content Converter component.
 * This model backs the authoring dialog where content authors
 * can enter a URL to convert into AEM content.
 */
@Model(
    adaptables = Resource.class,
    defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL
)
public class UrlConverterModel {

    @ValueMapValue
    @Default(values = "")
    private String sourceUrl;

    @ValueMapValue
    @Default(values = "/content/url-content-converter")
    private String targetPath;

    @ValueMapValue
    @Default(values = "")
    private String pageName;

    @ValueMapValue
    @Default(values = "")
    private String lastConversionResult;

    public String getSourceUrl() {
        return sourceUrl;
    }

    public String getTargetPath() {
        return targetPath;
    }

    public String getPageName() {
        return pageName;
    }

    public String getLastConversionResult() {
        return lastConversionResult;
    }

    public String getServletPath() {
        return "/bin/aemcc/convert";
    }
}
