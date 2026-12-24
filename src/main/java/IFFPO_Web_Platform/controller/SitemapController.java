package IFFPO_Web_Platform.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class SitemapController {
    private final String siteUrl;

    public SitemapController(@Value("${seo.site-url:https://ifp-perle.com}") String siteUrl) {
        this.siteUrl = siteUrl.replaceAll("/+$", "");
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    public String generateSitemap() {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        addUrl(xml, "/", "1.0");
        addUrl(xml, "/offres", "0.9");
        addUrl(xml, "/orientation", "0.8");
        addUrl(xml, "/archive", "0.6");
        xml.append("</urlset>");
        return xml.toString();
    }

    private void addUrl(StringBuilder xml, String path, String priority) {
        xml.append("  <url><loc>").append(siteUrl).append(path)
           .append("</loc><priority>").append(priority).append("</priority></url>\n");
    }
}
