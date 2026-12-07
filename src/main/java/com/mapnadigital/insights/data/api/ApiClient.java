package com.mapnadigital.insights.data.api;

public interface ApiClient {

    String USER_SVC = "user-svc";
    String SMS_SVC = "sms-svc";
    String DEVICE_SVC = "device-svc";
    String DATA_SVC = "data-svc";

    /** USER **/
    String USER_GET_ALL_SERIAL_NUMBER_BY_ACCESS_LEVEL = "user-get-all-serial-by-access-level";
    String USER_GET_COMPANY = "user-get-company";

    /** DEVICE **/
    String DEVICE_FIND_BY_SERIAL = "device-get-by-serial";
    String DEVICE_GET_ALL = "device-get-all";

    /** DEVICE_TYPE **/
    String DEVICE_TYPE_GET_BY_ID = "device-type-get-by-id";
    String DEVICE_TYPE_GET_ALL_NAMES = "device-type-get-all-names";

    /** DEVICE_MODEL **/
    String DEVICE_MODEL_GET_BY_ID = "device-model-get-by-id";

}
