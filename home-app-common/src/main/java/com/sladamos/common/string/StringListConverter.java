package com.sladamos.common.string;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

@Converter
public class StringListConverter implements AttributeConverter<List<String>, String> {

    private static final Logger log = LoggerFactory.getLogger(StringListConverter.class);
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final JavaType STRING_LIST =
            mapper.getTypeFactory().constructCollectionType(List.class, String.class);

    @Override
    public String convertToDatabaseColumn(List<String> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "[]";
        }
        try {
            return mapper.writeValueAsString(attribute);
        } catch (JacksonException e) {
            log.error("Failed to convert list to string", e);
            return "[]";
        }
    }

    @Override
    public List<String> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty() || dbData.equals("[]")) {
            return Collections.emptyList();
        }
        try {
            return mapper.readValue(dbData, STRING_LIST);
        } catch (JacksonException e) {
            log.error("Failed to convert string to list", e);
            return Collections.emptyList();
        }
    }
}
