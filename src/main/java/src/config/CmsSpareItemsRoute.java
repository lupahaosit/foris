package src.config;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.jackson.JacksonDataFormat;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import src.models.SpareItem;
import src.services.SpareItemPersistService;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CmsSpareItemsRoute extends RouteBuilder {

    private final SpareItemPersistService persistService;

    @Value("${cms.baseUrl}")
    private String baseUrl;

    @Value("${cms.studentId}")
    private int studentId;

    @Value("${cms.pageSize}")
    private int pageSize;

    @Override
    public void configure() {

        from("timer:cmsSpareItems?repeatCount=1&delay=1000")
                .routeId("cms-spares-full-flow")
                .setProperty("page").constant(0)
                .setProperty("allItems").constant(new ArrayList<SpareItem>())
                .setProperty("continue").constant(true)
                .log(LoggingLevel.INFO, "work started")

                .loopDoWhile(exchangeProperty("continue").isEqualTo(true))
                .process(e -> {
                    Integer page = e.getProperty("page", Integer.class);
                    if (page == null) page = 0;

                    String url = baseUrl
                            + "/students/" + studentId
                            + "/cms/spares?page=" + page
                            + "&size=" + pageSize;

                    e.getIn().setHeader(Exchange.HTTP_METHOD, "GET");
                    e.getIn().setHeader(Exchange.HTTP_URI, url);
                })
                .to("http://dummy")
                .convertBodyTo(String.class)
                .log(LoggingLevel.INFO, "CMS page=${exchangeProperty.page} body=${body}")

                .unmarshal().json(JsonLibrary.Jackson, SpareItem[].class)

                .process(e -> {
                    @SuppressWarnings("unchecked")
                    List<SpareItem> pageItems = (List<SpareItem>) e.getIn().getBody(List.class);

                    @SuppressWarnings("unchecked")
                    List<SpareItem> all = (List<SpareItem>) e.getProperty("allItems");

                    if (pageItems == null || pageItems.isEmpty()) {
                        e.setProperty("continue", false);
                        return;
                    }

                    all.addAll(pageItems);
                    e.setProperty("allItems", all);

                    Integer page = e.getProperty("page", Integer.class);
                    e.setProperty("page", page + 1);
                })
                .end()

                .process(e -> {
                    @SuppressWarnings("unchecked")
                    List<SpareItem> all = (List<SpareItem>) e.getProperty("allItems");
                    e.getIn().setBody(all);
                })
                .log(LoggingLevel.INFO, "Total items=${body.size}")
                //Сохраняем/обновляем новые данные
                .bean(persistService, "saveAll")
                //Выгружаем ВСЕ, и за прошлый период тоже
                .bean(persistService, "findAll")

                .process(e -> {
                    @SuppressWarnings("unchecked")
                    List<SpareItem> items = (List<SpareItem>) e.getIn().getBody(List.class);

                    StringBuilder sb = new StringBuilder();
                    for (SpareItem item : items) {
                        sb.append(nullSafe(item.getSpareCode())).append(';')
                                .append(nullSafe(item.getSpareName())).append(';')
                                .append(nullSafe(item.getSpareDescription())).append(';')
                                .append(nullSafe(item.getSpareType())).append(';')
                                .append(nullSafe(item.getSpareStatus())).append(';')
                                .append(nullSafe(item.getPrice())).append(';')
                                .append(nullSafe(item.getQuantity())).append(';')
                                .append(nullSafe(item.getUpdatedAt()))
                                .append('\n');
                    }
                    e.getIn().setBody(sb.toString(), String.class);
                })
                .setHeader(Exchange.CONTENT_TYPE).constant("text/csv; charset=UTF-8")
                .setHeader(Exchange.HTTP_METHOD).constant("POST")
                .setHeader(Exchange.HTTP_URI).simple(baseUrl + "/students/" + studentId + "/report/csv")
                .to("http://dummy")
                .convertBodyTo(String.class)
                .log(LoggingLevel.INFO, "Report response=${body}");
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }
}