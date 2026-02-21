# URL to AEM Content Converter

An AEM Cloud Service utility that fetches content from a given URL and converts it into AEM-ready pages using **Core Components** and **Editable Templates**.

## Overview

This project provides:
- **URL content fetching and parsing** via Jsoup — extracts headings, paragraphs, images, lists, embeds, and more
- **Automatic mapping to AEM Core Components** — each HTML element maps to the appropriate Core Component (Title, Text, Image, List, Separator, Button, Embed, Teaser)
- **Editable Templates** — created pages use editable templates with responsive grid layout containers, fully authorable in AEM's Page Editor
- **Servlet API endpoint** (`/bin/aemcc/convert`) for programmatic or UI-driven conversion
- **Author-facing UI component** — a drag-and-drop component that lets content authors enter a URL and trigger conversion directly from the page editor

## Project Structure

```
url-content-converter/
├── core/                    # OSGi bundle: services, models, servlets
│   ├── services/
│   │   ├── UrlContentService       # Fetches and parses URL into structured content
│   │   └── ContentCreatorService   # Creates AEM pages from parsed content
│   ├── models/
│   │   ├── ParsedContent           # Structured content model
│   │   ├── ContentBlock            # Individual content block (maps to Core Component)
│   │   └── UrlConverterModel       # Sling Model for the converter component
│   └── servlets/
│       └── UrlContentConverterServlet  # POST endpoint for conversion
├── ui.apps/                 # AEM components and clientlibs
│   └── components/
│       ├── page/            # Page component (proxies Core Components Page v3)
│       ├── urlcontentconverter/  # Converter tool component with dialog
│       ├── importedcontent/ # Metadata display for imported pages
│       ├── title/           # Proxy → core/wcm/components/title/v3
│       ├── text/            # Proxy → core/wcm/components/text/v2
│       ├── image/           # Proxy → core/wcm/components/image/v3
│       ├── container/       # Proxy → core/wcm/components/container/v1
│       ├── separator/       # Proxy → core/wcm/components/separator/v1
│       ├── button/          # Proxy → core/wcm/components/button/v2
│       ├── embed/           # Proxy → core/wcm/components/embed/v1
│       ├── teaser/          # Proxy → core/wcm/components/teaser/v2
│       └── list/            # Proxy → core/wcm/components/list/v4
├── ui.apps.structure/       # Repository structure package
├── ui.content/              # Editable templates and sample content
│   ├── templates/
│   │   ├── content-page/    # Template for imported content pages
│   │   └── converter-page/  # Template for the converter tool page
│   └── content/             # Site structure (/content/url-content-converter)
├── ui.config/               # OSGi configurations for AEM Cloud
├── ui.frontend/             # Frontend build (webpack)
└── all/                     # Deployment package (embeds all sub-packages)
```

## How It Works

1. **Author enters a URL** in the URL Content Converter component (or calls the servlet API)
2. **UrlContentService** fetches the HTML using Jsoup and parses it into `ContentBlock` objects
3. Each `ContentBlock` maps to an AEM Core Component:
   - `<h1>`–`<h6>` → `core/wcm/components/title/v3/title`
   - `<p>` → `core/wcm/components/text/v2/text`
   - `<img>` → `core/wcm/components/image/v3/image`
   - `<ul>/<ol>` → `core/wcm/components/text/v2/text` (rich text list)
   - `<hr>` → `core/wcm/components/separator/v1/separator`
   - `<iframe>/<video>` → `core/wcm/components/embed/v1/embed`
   - Links with button CSS classes → `core/wcm/components/button/v2/button`
4. **ContentCreatorService** creates a new AEM page using the Content Page editable template and populates it with the mapped components inside a responsive grid container
5. The created page is fully editable in AEM's Page Editor

## API Usage

### Servlet Endpoint

```
POST /bin/aemcc/convert
Content-Type: application/x-www-form-urlencoded

Parameters:
  url         = https://example.com/source-page
  parentPath  = /content/url-content-converter/us/en
  pageName    = my-imported-page
```

Response (JSON):
```json
{
  "success": true,
  "pagePath": "/content/url-content-converter/us/en/my-imported-page",
  "title": "Source Page Title",
  "componentCount": 12,
  "message": "Page created successfully from URL: https://example.com/source-page"
}
```

## Build & Deploy

### Prerequisites
- Java 11+
- Maven 3.6.3+
- AEM Cloud Service SDK (for local development)

### Build

```bash
# Full build
mvn clean install

# Build and deploy to local AEM author
mvn clean install -PautoInstallSinglePackage

# Build only the core bundle
mvn clean install -pl core
```

### Deploy to AEM Cloud Service

Upload the `all/target/url-content-converter.all-1.0.0-SNAPSHOT.zip` package via Cloud Manager or install it through Package Manager.

## Configuration

The `UrlContentService` is configurable via OSGi:

| Property | Default | Description |
|---|---|---|
| `connectionTimeout` | 10000 | HTTP connection timeout in milliseconds |
| `userAgent` | `Mozilla/5.0 (compatible; AEM-Content-Converter/1.0)` | User-Agent header for HTTP requests |
| `maxBodySize` | 5242880 (5 MB) | Maximum response body size |
| `followRedirects` | true | Whether to follow HTTP redirects |

Configure via OSGi console or `ui.config` JSON files.

## Technology Stack

- **AEM Cloud Service SDK**
- **AEM Core Components v2.25.4** (proxy pattern)
- **Editable Templates** with responsive grid layout
- **Sling Models** for component backing
- **OSGi Declarative Services** (R7 annotations)
- **Jsoup** for HTML fetching and parsing
- **Gson** for JSON serialization
- **JUnit 5 + Mockito + wcm.io AEM Mock** for testing
- **Webpack** for frontend build pipeline
