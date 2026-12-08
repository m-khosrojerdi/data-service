package com.mapnadigital.insights.data.enumeration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests of {@link Operator}: the JSON/database form of an operator is its symbol, and an unsupported value must
 * be rejected instead of being stored.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
class OperatorTest {

    private final Operator.JpaConverter converter = new Operator.JpaConverter();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void resolvesTheFourSupportedSymbols() {
        assertEquals(Operator.PLUS, Operator.fromSymbol("+"));
        assertEquals(Operator.MINUS, Operator.fromSymbol("-"));
        assertEquals(Operator.MULTIPLY, Operator.fromSymbol("*"));
        assertEquals(Operator.DIVIDE, Operator.fromSymbol("/"));
    }

    @Test
    void resolvesTheConstantNameAsWell() {
        assertEquals(Operator.MULTIPLY, Operator.fromSymbol("MULTIPLY"));
        assertEquals(Operator.MULTIPLY, Operator.fromSymbol("multiply"));
    }

    @Test
    void resolvesNullToNull() {
        assertNull(Operator.fromSymbol(null));
    }

    @Test
    void rejectsAnUnsupportedSymbol() {
        assertThrows(IllegalArgumentException.class, () -> Operator.fromSymbol("%"));
    }

    @Test
    void convertsToAndFromTheDatabaseSymbol() {
        assertEquals("*", converter.convertToDatabaseColumn(Operator.MULTIPLY));
        assertEquals(Operator.MULTIPLY, converter.convertToEntityAttribute("*"));
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
    }

    @Test
    void isWrittenAsItsSymbolInJson() throws Exception {
        assertEquals("\"*\"", objectMapper.writeValueAsString(Operator.MULTIPLY));
        assertEquals(Operator.DIVIDE, objectMapper.readValue("\"/\"", Operator.class));
    }

    @Test
    void isReadFromTheSymbolOfTheTagRequest() throws Exception {
        TopicTreeRequestDto request = objectMapper.readValue(
                "{\"deviceTypeName\":\"ls_bs\",\"tag\":\"acptt\",\"operator\":\"-\",\"round\":2}",
                TopicTreeRequestDto.class);

        assertEquals(Operator.MINUS, request.getOperator());
        assertEquals(2, request.getRound());
    }

    @Test
    void rejectsAnUnsupportedSymbolOfTheTagRequest() {
        assertThrows(Exception.class, () -> objectMapper.readValue(
                "{\"deviceTypeName\":\"ls_bs\",\"tag\":\"acptt\",\"operator\":\"%\"}",
                TopicTreeRequestDto.class));
    }

}
