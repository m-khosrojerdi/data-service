package com.mapnadigital.insights.data.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.Serializable;

/**
 * Operation applied to the value of a topic-tree tag.
 * <p>
 * Two families of values are supported:
 * <ul>
 *     <li>the four arithmetic symbols {@code +}, {@code -}, {@code *} and {@code /};</li>
 *     <li>the aggregation functions of {@code data_history.fnc_get_aggr_data} ({@code avg}, {@code min}, {@code max},
 *     {@code sum}, {@code count}, {@code last}, {@code delta}, {@code stddev}), which a client may assign to a tag
 *     to request the aggregated form of its value.</li>
 * </ul>
 * The constant names exist because Java identifiers cannot be the symbols themselves, but everything outside the Java
 * code (JSON contract and {@code data_history.topic_tree} column) uses the symbol, which is what a consumer of the
 * tag needs:
 * <ul>
 *     <li>JSON: {@code "operator": "*"} or {@code "operator": "avg"} in and out, see {@link #getSymbol()} and
 *     {@link #fromSymbol(String)};</li>
 *     <li>database: the {@code operator} column stores the symbol through {@link JpaConverter}.</li>
 * </ul>
 * The symbols of the aggregation functions are lowercase words, so they are matched case-insensitively and always
 * stored in lowercase ({@code "AVG"} in, {@code avg} stored). An unsupported symbol is rejected by
 * {@link #fromSymbol(String)}, which turns an unknown request value into a {@code 400 Bad Request} instead of
 * silently storing it.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
public enum Operator implements Serializable {

    PLUS("+"),
    MINUS("-"),
    MULTIPLY("*"),
    DIVIDE("/"),
    AVG("avg"),
    MIN("min"),
    MAX("max"),
    SUM("sum"),
    COUNT("count"),
    LAST("last"),
    DELTA("delta"),
    STDDEV("stddev");

    private final String symbol;

    Operator(String symbol) {
        this.symbol = symbol;
    }

    @JsonValue
    public String getSymbol() {
        return symbol;
    }

    /**
     * Resolves an operator from its symbol (the wire and database form). The constant name is accepted as well, so a
     * client that sends {@code "MULTIPLY"} instead of {@code "*"} is not rejected over a naming detail. The comparison
     * ignores the case, so {@code "AVG"}, {@code "Avg"} and {@code "avg"} all resolve to {@link #AVG}, whose stored
     * symbol is always the lowercase {@code avg}.
     *
     * @param value symbol ({@code +}, {@code -}, {@code *}, {@code /}, {@code avg}, {@code min}, {@code max},
     *              {@code sum}, {@code count}, {@code last}, {@code delta}, {@code stddev}) or constant name of the
     *              operator
     * @return the matching operator, or {@code null} when {@code value} is {@code null}
     * @throws IllegalArgumentException when the value is not one of the supported operators
     */
    @JsonCreator
    public static Operator fromSymbol(String value) {
        if (value == null) {
            return null;
        }
        for (Operator operator : values()) {
            if (operator.symbol.equalsIgnoreCase(value) || operator.name().equalsIgnoreCase(value)) {
                return operator;
            }
        }
        throw new IllegalArgumentException("Unsupported operator: " + value);
    }

    /**
     * Stores the operator as its symbol, so the column stays readable and usable by the services that consume
     * {@code data_history.topic_tree} without knowing the names of this enum.
     */
    @Converter
    public static class JpaConverter implements AttributeConverter<Operator, String> {

        @Override
        public String convertToDatabaseColumn(Operator attribute) {
            return attribute == null ? null : attribute.getSymbol();
        }

        @Override
        public Operator convertToEntityAttribute(String dbData) {
            return fromSymbol(dbData);
        }
    }

}
