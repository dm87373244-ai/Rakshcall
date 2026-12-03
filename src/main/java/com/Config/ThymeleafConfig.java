package com.Config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.WebApplicationTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

public class ThymeleafConfig {

    private static TemplateEngine engine;

    public static synchronized TemplateEngine getTemplateEngine(
            ServletContext servletContext) {

        if (engine == null) {
            JakartaServletWebApplication application =
                    JakartaServletWebApplication.buildApplication(servletContext);

            WebApplicationTemplateResolver resolver =
                    new WebApplicationTemplateResolver(application);

            resolver.setPrefix("/WEB-INF/templates/");
            resolver.setSuffix(".html");
            resolver.setTemplateMode(TemplateMode.HTML);
            resolver.setCharacterEncoding("UTF-8");
            resolver.setCacheable(false);

            engine = new TemplateEngine();
            engine.setTemplateResolver(resolver);
        }

        return engine;
    }

    // WebContext is required for @{/...} links (context path) to work
    public static WebContext createContext(HttpServletRequest req,
                                           HttpServletResponse resp,
                                           ServletContext servletContext) {

        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);

        return new WebContext(application.buildExchange(req, resp));
    }
}

