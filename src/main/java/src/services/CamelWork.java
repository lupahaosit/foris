package src.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVWriter;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import src.models.SpareItem;
import org.apache.camel.CamelContext;
import org.apache.camel.LoggingLevel;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.impl.DefaultCamelContext;
import org.springframework.stereotype.Service;
import src.repository.SpareItemRepository;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CamelWork {

    private final Long STUDENTID = 3L;
    private final SpareItemRepository spareItemRepository;

    @PostConstruct
    public void executeWork() throws Exception {
        List<SpareItem> items = getItems();
        System.out.println("work started");
        spareItemRepository.saveAll(items);
        sendItems(items);
    }

    private List<SpareItem> getItems() throws Exception {
        List<SpareItem> items = new ArrayList<>();
        List<SpareItem> readValues = null;
        Integer iterator = 0;
        do {
            ProducerTemplate template = getTemplate(iterator);
            String jsonBody = template.requestBody("direct:start", null, String.class); // запускаем маршрут вручную
            ObjectMapper mapper = new ObjectMapper();
            readValues = mapper.readValue(jsonBody, new TypeReference<>() {});
            items.addAll(readValues);
            iterator++;
        } while (!readValues.isEmpty());
        return items;
    }

    private ProducerTemplate getTemplate(Integer page) throws Exception {

        CamelContext context = new DefaultCamelContext();

        context.addRoutes(new RouteBuilder() {
            @Override
            public void configure() throws Exception {
                from("direct:start")
                        .to("http://212.237.219.35:8080/students/" + STUDENTID + "/cms/spares?page=" + page + "&size=10")
                        .log(LoggingLevel.INFO, " Текст: ${body}");
            }
        });
        context.start();
        return context.createProducerTemplate();
    }

    private void sendItems(List<SpareItem> items) throws Exception {
        StringWriter writer = new StringWriter();
        CSVWriter csvWriter = new CSVWriter(
                writer,
                ';',
                CSVWriter.NO_QUOTE_CHARACTER,
                CSVWriter.DEFAULT_ESCAPE_CHARACTER,
                "\n"
        );

        for (SpareItem item : items) {
            csvWriter.writeNext(new String[]{
                    item.getSpareCode(),
                    item.getSpareName(),
                    item.getSpareDescription(),
                    item.getSpareType(),
                    item.getSpareStatus(),
                    item.getPrice(),
                    item.getQuantity(),
                    item.getUpdatedAt()
            }, false);
        }

        csvWriter.close();
        String csvBody = writer.toString();

        CamelContext context = new DefaultCamelContext();
        context.addRoutes(new RouteBuilder() {
            @Override
            public void configure() throws Exception {
                from("direct:start")
                        .setBody(constant(csvBody))
                        .setHeader("Content-Type", constant("text/csv; charset=UTF-8"))
                        .to("http://212.237.219.35:8080/students/" + STUDENTID + "/report/csv")
                        .log(LoggingLevel.INFO, "Итог: ${body}");
            }
        });

        context.start();
        ProducerTemplate template = context.createProducerTemplate();
        template.sendBody("direct:start", csvBody);
    }

}
