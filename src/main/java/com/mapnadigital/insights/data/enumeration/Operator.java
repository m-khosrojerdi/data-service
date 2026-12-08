package com.mapnadigital.insights.data.enumeration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.Serializable;

/**
 * Arithmetic operator applied to the value of a topic-tree tag.
 * <p>
 * Only the four basic operators are supported. The constant names exist because Java identifiers cannot be the
 * symbols themselves, but everything outside the Java code (JSON contract and {@code data_history.topic_tree}
 * column) uses the symbol, which is what a consumer of the tag needs:
 * <ul>
 *     <li>JSON: {@code "operator": "*"} in and out, see {@link #getSymbol()} and {@link #fromSymbol(String)};</li>
 *     <li>database: the {@code operator} column stores the symbol through {@link JpaConverter}.</li>
 * </ul>
 * An unsupported symbol is rejected by {@link #fromSymbol(String)}, which turns an unknown request value into a
 * {@code 400 Bad Request} instead of silently storing it.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
public enum Operator implements Serializable {

    PLUS("+"),
    MINUS("-"),
    MULTIPLY("*"),
    DIVIDE("/");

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
     * client that sends {@code "MULTIPLY"} instead of {@code "*"} is not rejected over a naming detail.
     *
     * @param value symbol ({@code +}, {@code -}, {@code *}, {@code /}) or constant name of the operator
     * @return the matching operator, or {@code null} when {@code value} is {@code null}
     * @throws IllegalArgumentException when the value is not one of the four operators
     */
    @JsonCreator
    public static Operator fromSymbol(String value) {
        if (value == null) {
            return null;
        }
        for (Operator operator : values()) {
            if (operator.symbol.equals(value) || operator.name().equalsIgnoreCase(value)) {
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
