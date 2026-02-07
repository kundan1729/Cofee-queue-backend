package com.coffeeshop.enums;

public enum AlertType {

    /** Order approaching or exceeding 8-minute wait threshold */
    LONG_WAIT,

    /** Order exceeded 10-minute maximum wait */
    TIMEOUT,

    /** All baristas are busy and queue is growing */
    ALL_BARISTAS_BUSY,

    /** Queue size exceeds a threshold */
    QUEUE_OVERLOAD
}
