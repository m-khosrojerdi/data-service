package com.mapnadigital.insights.data.model.view;

import java.io.Serializable;
import java.time.LocalDateTime;


public interface DataProjection extends Serializable {

    Double getValue();

    LocalDateTime getDateTime();

}
