package com.mapnadigital.insights.data.enumeration;

import lombok.Getter;

/**
 * Commands accepted on the service command topic of the broker.
 * <p>
 * The values are a wire contract, not an internal detail: the consumer of the computed values ({@code
 * mind-grpc-service}) compares the payload of a command with the {@code value} of its own
 * {@code com.mapnadigital.insights.grpc.enumeration.ServiceCommand}, so the two enumerations have to be changed together.
 * The payload is the bare number, without a name and without JSON, because that is what the consumer already parses.
 *
 * @author Mohammad Khosrojerdi khosrojerdi.mohammad@gmail.com
 * @since 1.0
 */
@Getter
public enum ServiceCommand {

    /**
     * Rebuilds the persisted topics of the consumer.
     */
    PERSIST_RESTART("1");

    private final String value;

    ServiceCommand(String value) {
        this.value = value;
    }

}
