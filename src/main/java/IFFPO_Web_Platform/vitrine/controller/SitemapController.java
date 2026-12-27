package IFFPO_Web_Platform.vitrine.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class SitemapController {
    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    public String generateSitemap(HttpServletRequest request) {
        String siteUrl = getPublicBaseUrl(request);
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        addUrl(xml, siteUrl, "/", "1.0");
        addUrl(xml, siteUrl, "/offres", "0.9");
        addUrl(xml, siteUrl, "/orientation", "0.8");
        addUrl(xml, siteUrl, "/archive", "0.6");
        xml.append("</urlset>");
        return xml.toString();
    }

    private String getPublicBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean standardPort = ("http".equalsIgnoreCase(scheme) && port == 80)
                || ("https".equalsIgnoreCase(scheme) && port == 443);
        return scheme + "://" + host + (standardPort ? "" : ":" + port);
    }

    private void addUrl(StringBuilder xml, String siteUrl, String path, String priority) {
        xml.append("  <url><loc>").append(siteUrl).append(path)
                .append("</loc><priority>").append(priority)
                .append("</priority></url>\n");
    }
}
