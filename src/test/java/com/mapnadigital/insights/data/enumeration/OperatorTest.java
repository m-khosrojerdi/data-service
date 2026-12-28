package com.mapnadigital.insights.data.enumeration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mapnadigital.insights.data.dto.topicTree.TopicTreeRequestDto;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link Operator}: the JSON/database form of an operator is its symbol, and an unsupported value must
 * be rejected instead of being stored.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
class OperatorTest {

    private static final List<String> AGGREGATIONS = List.of(
            "avg", "min", "max", "sum", "count", "last", "delta", "stddev");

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
    void resolvesTheAggregationFunctions() {
        assertEquals(Operator.AVG, Operator.fromSymbol("avg"));
        assertEquals(Operator.MIN, Operator.fromSymbol("min"));
        assertEquals(Operator.MAX, Operator.fromSymbol("max"));
        assertEquals(Operator.SUM, Operator.fromSymbol("sum"));
        assertEquals(Operator.COUNT, Operator.fromSymbol("count"));
        assertEquals(Operator.LAST, Operator.fromSymbol("last"));
        assertEquals(Operator.DELTA, Operator.fromSymbol("delta"));
        assertEquals(Operator.STDDEV, Operator.fromSymbol("stddev"));
    }

    @Test
    void resolvesTheAggregationFunctionsWhateverTheCaseAndStoresThemLowercase() {
        assertEquals(Operator.AVG, Operator.fromSymbol("AVG"));
        assertEquals(Operator.AVG, Operator.fromSymbol("Avg"));
        assertEquals("avg", Operator.fromSymbol("AVG").getSymbol());
        assertThrows(IllegalArgumentException.class, () -> Operator.fromSymbol("median"));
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
    void convertsAnAggregationToAndFromTheDatabaseSymbol() {
        assertEquals("avg", converter.convertToDatabaseColumn(Operator.AVG));
        assertEquals(Operator.AVG, converter.convertToEntityAttribute("avg"));
    }

    @Test
    void isWrittenAsItsSymbolInJson() throws Exception {
        assertEquals("\"*\"", objectMapper.writeValueAsString(Operator.MULTIPLY));
        assertEquals(Operator.DIVIDE, objectMapper.readValue("\"/\"", Operator.class));
        assertEquals("\"avg\"", objectMapper.writeValueAsString(Operator.AVG));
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
    void isReadFromAnAggregationOfTheTagRequest() throws Exception {
        TopicTreeRequestDto request = objectMapper.readValue(
                "{\"deviceTypeName\":\"ls_bs\",\"tag\":\"acptt\",\"operator\":\"AVG\"}",
                TopicTreeRequestDto.class);

        assertEquals(Operator.AVG, request.getOperator());
        assertEquals("avg", request.getOperator().getSymbol());
    }

    @Test
    void rejectsAnUnsupportedSymbolOfTheTagRequest() {
        assertThrows(Exception.class, () -> objectMapper.readValue(
                "{\"deviceTypeName\":\"ls_bs\",\"tag\":\"acptt\",\"operator\":\"%\"}",
                TopicTreeRequestDto.class));
    }

    /**
     * The database check constraint of {@code data_history.topic_tree.operator} must accept every symbol of the enum,
     * otherwise a value accepted by the controller is rejected on insert/update.
     */
    @Test
    void everySymbolIsAcceptedByTheDatabaseConstraint() throws Exception {
        Path migration = Path.of("db", "migration", "20261207-topic-tree-operator-aggregations.sql");
        assertTrue(Files.exists(migration), "the operator migration must exist: " + migration.toAbsolutePath());
        String sql = Files.readString(migration).toLowerCase();

        for (Operator operator : Operator.values()) {
            assertTrue(sql.contains("'" + operator.getSymbol() + "'"),
                    "the check constraint must accept the symbol: " + operator.getSymbol());
        }
        for (String aggregation : AGGREGATIONS) {
            assertEquals(aggregation, Operator.fromSymbol(aggregation).getSymbol());
        }
    }

}
