(function () {
    "use strict";

    /**
     * URL Content Converter - Client-side logic
     * Handles form submission for converting URL content to AEM pages.
     */
    function UrlConverter(element) {
        var self = this;
        self.element = element;
        self.servletPath = element.dataset.servletPath || "/bin/aemcc/convert";

        self.form = element.querySelector('[data-cmp-hook-urlconverter="form"]');
        self.urlInput = element.querySelector('[data-cmp-hook-urlconverter="urlInput"]');
        self.pathInput = element.querySelector('[data-cmp-hook-urlconverter="pathInput"]');
        self.nameInput = element.querySelector('[data-cmp-hook-urlconverter="nameInput"]');
        self.submitBtn = element.querySelector('[data-cmp-hook-urlconverter="submitBtn"]');
        self.resultDiv = element.querySelector('[data-cmp-hook-urlconverter="result"]');
        self.resultContent = element.querySelector('[data-cmp-hook-urlconverter="resultContent"]');
        self.loadingDiv = element.querySelector('[data-cmp-hook-urlconverter="loading"]');

        if (self.form) {
            self.form.addEventListener("submit", function (e) {
                e.preventDefault();
                self.convert();
            });
        }
    }

    UrlConverter.prototype.convert = function () {
        var self = this;

        var url = self.urlInput ? self.urlInput.value.trim() : "";
        var parentPath = self.pathInput ? self.pathInput.value.trim() : "";
        var pageName = self.nameInput ? self.nameInput.value.trim() : "";

        if (!url || !parentPath || !pageName) {
            self.showResult("error", "Please fill in all required fields.");
            return;
        }

        self.setLoading(true);

        var formData = new FormData();
        formData.append("url", url);
        formData.append("parentPath", parentPath);
        formData.append("pageName", pageName);

        fetch(self.servletPath, {
            method: "POST",
            body: formData,
            credentials: "same-origin"
        })
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            self.setLoading(false);
            if (data.success) {
                self.showResult("success",
                    "<strong>Page created successfully!</strong><br>" +
                    "Path: <a href='" + data.pagePath + ".html' target='_blank'>" + data.pagePath + "</a><br>" +
                    "Title: " + (data.title || "N/A") + "<br>" +
                    "Components: " + data.componentCount +
                    "<br><br><a href='/editor.html" + data.pagePath + ".html' class='cmp-url-converter__edit-link'>Open in Editor</a>"
                );
            } else {
                self.showResult("error", data.error || "An unknown error occurred.");
            }
        })
        .catch(function (error) {
            self.setLoading(false);
            self.showResult("error", "Request failed: " + error.message);
        });
    };

    UrlConverter.prototype.setLoading = function (isLoading) {
        if (this.loadingDiv) {
            this.loadingDiv.style.display = isLoading ? "block" : "none";
        }
        if (this.submitBtn) {
            this.submitBtn.disabled = isLoading;
        }
        if (this.resultDiv && isLoading) {
            this.resultDiv.style.display = "none";
        }
    };

    UrlConverter.prototype.showResult = function (type, message) {
        if (this.resultDiv) {
            this.resultDiv.style.display = "block";
            this.resultDiv.className = "cmp-url-converter__result cmp-url-converter__result--" + type;
        }
        if (this.resultContent) {
            this.resultContent.innerHTML = message;
        }
    };

    // Initialize all URL converter components on the page
    function init() {
        var elements = document.querySelectorAll('[data-cmp-is="urlConverter"]');
        for (var i = 0; i < elements.length; i++) {
            new UrlConverter(elements[i]);
        }
    }

    if (document.readyState !== "loading") {
        init();
    } else {
        document.addEventListener("DOMContentLoaded", init);
    }
})();
